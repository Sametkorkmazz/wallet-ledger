package com.sametkorkmaz.walletledger.ledger.service;

import com.sametkorkmaz.walletledger.TestcontainersConfiguration;
import com.sametkorkmaz.walletledger.ledger.domain.Account;
import com.sametkorkmaz.walletledger.ledger.domain.AccountId;
import com.sametkorkmaz.walletledger.ledger.domain.AccountNotFoundException;
import com.sametkorkmaz.walletledger.ledger.domain.Currency;
import com.sametkorkmaz.walletledger.ledger.domain.EntryType;
import com.sametkorkmaz.walletledger.ledger.domain.ErrorCode;
import com.sametkorkmaz.walletledger.ledger.domain.Money;
import com.sametkorkmaz.walletledger.ledger.domain.UserId;
import com.sametkorkmaz.walletledger.ledger.persistence.AccountStore;
import com.sametkorkmaz.walletledger.ledger.persistence.IdempotencyStore;
import com.sametkorkmaz.walletledger.ledger.persistence.LedgerStore;
import com.sametkorkmaz.walletledger.ledger.persistence.TestData;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
public class PostingServiceIntegrationTest {

    @Autowired
    JdbcTemplate jdbcTemplate;
    @Autowired
    PostingService postingService;
    @Autowired
    AccountStore accountStore;
    @Autowired
    LedgerStore ledgerStore;
    @Autowired
    TransactionTemplate transactionTemplate;
    @Autowired
    IdempotencyStore idempotencyStore;

    private static LineRequest createLineRequest(UUID accountId, BigDecimal amount) {
        return new LineRequest(AccountId.of(accountId), amount);
    }

    private static void awaitOrFail(CountDownLatch latch) {
        try {
            if (!latch.await(10, TimeUnit.SECONDS)) {
                throw new IllegalStateException("Request A was never released");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
    }

    @BeforeEach
    void cleanTables() {
        TestData.cleanTables(jdbcTemplate);
    }

    @Nested
    @DisplayName("Transaction behaviour")
    class TransactionBehaviour {
        @Test
        void savesEntryAndAllLinesTogether() {
            UUID account1 = TestData.insertAccount(jdbcTemplate);
            UUID account2 = TestData.insertAccount(jdbcTemplate);
            TestData.insertTopUp(jdbcTemplate, account2, "150.00");
            Map<AccountId, Account> accounts = accountStore.findByIds(List.of(AccountId.of(account1), AccountId.of(account2)));
            LineRequest lineRequest1 = createLineRequest(account1, new BigDecimal("100"));
            LineRequest lineRequest2 = createLineRequest(account2, new BigDecimal("-100"));
            UUID saved = postingService.postLedger("TEST", EntryType.TOP_UP, List.of(lineRequest1, lineRequest2));
            String entryType = jdbcTemplate.queryForObject(
                    "SELECT entry_type FROM journal_entries WHERE id = ?", String.class, saved);
            assertThat(entryType).isEqualTo("TOP_UP");
            Money line1Balance = ledgerStore.balanceOf(accounts.get(AccountId.of(account1)));
            Money line2Balance = ledgerStore.balanceOf(accounts.get(AccountId.of(account2)));
            assertThat(line1Balance).isEqualTo(Money.of(accounts.get(AccountId.of(account1)).currency(), "100"));
            assertThat(line2Balance).isEqualTo(Money.of(accounts.get(AccountId.of(account2)).currency(), "50"));
        }

        @Test
        void savesNothingWhenAnAccountIsUnknown() {
            UUID account1 = TestData.insertAccount(jdbcTemplate);
            LineRequest lineRequest1 = createLineRequest(account1, new BigDecimal("100"));
            LineRequest lineRequest2 = createLineRequest(UUID.randomUUID(), new BigDecimal("-100"));
            assertThatThrownBy(() -> postingService.postLedger("TEST", EntryType.TOP_UP, List.of(lineRequest1, lineRequest2)))
                    .isInstanceOf(AccountNotFoundException.class);
            int lines = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM journal_lines", Integer.class);
            int entries = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM journal_entries", Integer.class);
            assertThat(lines).isZero();
            assertThat(entries).isZero();
        }
    }

    @Nested
    @DisplayName("Idempotency")
    class Idempotency {

        @Test
        void returnsInProgressWhenSameKeyIsHeldByAnotherTransaction() throws Exception {
            UUID userId = TestData.insertUser(jdbcTemplate);
            AccountId from = AccountId.of(TestData.insertAccount(jdbcTemplate, userId));
            AccountId to = AccountId.of(TestData.insertAccount(jdbcTemplate));
            UUID key = UUID.randomUUID();
            CountDownLatch keyInserted = new CountDownLatch(1);
            CountDownLatch release = new CountDownLatch(1);
            Future<Void> requestA = CompletableFuture.runAsync(() -> {
                transactionTemplate.executeWithoutResult(status -> {
                    idempotencyStore.tryInsert(UserId.of(userId), key, "hash-of-request-a");
                    keyInserted.countDown();
                    awaitOrFail(release);
                    status.setRollbackOnly();
                });
            });

            try {
                assertThat(keyInserted.await(5, TimeUnit.SECONDS)).isTrue();
                assertThatThrownBy(() -> postingService.createTransfer(UserId.of(userId), key, from, to, "10.00", "rent"))
                        .isInstanceOf(IdempotencyRequestInProgressException.class);
            } finally {
                release.countDown();
            }
            requestA.get(10, TimeUnit.SECONDS);

            assertThat(jdbcTemplate.queryForObject("SELECT count(*) from idempotency_keys", Integer.class)).isZero();
            assertThat(jdbcTemplate.queryForObject("SELECT count(*) from journal_entries", Integer.class)).isZero();
        }

        @Test
        void replaysWhenSameKeyAndBodyAreSentTwice() {
            UUID userId = TestData.insertUser(jdbcTemplate);
            AccountId from = AccountId.of(TestData.insertAccount(jdbcTemplate, userId));
            TestData.insertTopUp(jdbcTemplate, from.value(), "50.00");
            AccountId to = AccountId.of(TestData.insertAccount(jdbcTemplate));
            UUID key = UUID.randomUUID();

            TransferResult saved = postingService.createTransfer(UserId.of(userId), key, from, to, "10.00", "rent");
            TransferResult replayed = postingService.createTransfer(UserId.of(userId), key, from, to, "10.00", "rent");

            assertThat(saved.replayed()).isFalse();
            assertThat(replayed.entryId()).isEqualTo(saved.entryId());
            assertThat(replayed.replayed()).isTrue();
            assertThat(jdbcTemplate.queryForObject("SELECT count(*) FROM journal_entries where created_by = ?", Integer.class, userId)).isEqualTo(1);
        }

        @Test
        void throwsKeyReusedWhenSameKeyIsSentWithDifferentAmount() {
            UUID userId = TestData.insertUser(jdbcTemplate);
            AccountId from = AccountId.of(TestData.insertAccount(jdbcTemplate, userId));
            TestData.insertTopUp(jdbcTemplate, from.value(), "50.00");
            AccountId to = AccountId.of(TestData.insertAccount(jdbcTemplate));
            UUID key = UUID.randomUUID();

            postingService.createTransfer(UserId.of(userId), key, from, to, "10.00", "rent");
            assertThatThrownBy(() -> postingService.createTransfer(UserId.of(userId), key, from, to, "15.00", "rent"))
                    .isInstanceOfSatisfying(IdempotencyKeyReusedException.class, (e) -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.IDEMPOTENCY_KEY_REUSED));

            assertThat(jdbcTemplate.queryForObject("SELECT count(*) FROM journal_entries where created_by = ?", Integer.class, userId)).isEqualTo(1);
        }
    }

    @Nested
    @DisplayName("Overdraft")
    class Overdraft {

        @Test
        void allowsTransferThatLeavesBalanceAtExactlyZero() {
            UUID userId = TestData.insertUser(jdbcTemplate);
            AccountId from = AccountId.of(TestData.insertAccount(jdbcTemplate, userId));
            TestData.insertTopUp(jdbcTemplate, from.value(), "10.00");
            AccountId to = AccountId.of(TestData.insertAccount(jdbcTemplate));
            UUID key = UUID.randomUUID();

            postingService.createTransfer(UserId.of(userId), key, from, to, "10.00", "rent");

            assertThat(ledgerStore.balanceOf(new Account(from, UserId.of(userId), Currency.EUR))).isEqualTo(Money.of(Currency.EUR, "0.00"));
        }

        @Test
        void allowsTopUpThatTakesExternalAccountNegative() {
            UUID userId = TestData.insertUser(jdbcTemplate);
            AccountId to = AccountId.of(TestData.insertAccount(jdbcTemplate, userId));
            AccountId external = AccountId.of(TestData.insertAccount(jdbcTemplate, null));
            postingService.postLedger("top up", EntryType.TOP_UP, List.of(createLineRequest(external.value(), new BigDecimal("-100.00")),
                    createLineRequest(to.value(), new BigDecimal("100.00"))));
            assertThat(ledgerStore.balanceOf(new Account(external, null, Currency.EUR))).isEqualTo(Money.of(Currency.EUR, "-100.00"));
            assertThat(ledgerStore.balanceOf(new Account(to, UserId.of(userId), Currency.EUR))).isEqualTo(Money.of(Currency.EUR, "100.00"));
        }

        @Test
        void rejectsTransferThatOverdrawsByOneCentAndSavesNothing() {
            UUID userId = TestData.insertUser(jdbcTemplate);
            AccountId from = AccountId.of(TestData.insertAccount(jdbcTemplate, userId));
            TestData.insertTopUp(jdbcTemplate, from.value(), "10.00");
            AccountId to = AccountId.of(TestData.insertAccount(jdbcTemplate));
            UUID key = UUID.randomUUID();
            UUID key2 = UUID.randomUUID();

            postingService.createTransfer(UserId.of(userId), key, from, to, "10.00", "rent");
            assertThatThrownBy(() -> postingService.createTransfer(UserId.of(userId), key2, from, to, "10.01", "rent"))
                    .isInstanceOfSatisfying(InsufficientFundsException.class, (e) -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.INSUFFICIENT_FUNDS));

            assertThat(jdbcTemplate.queryForObject("SELECT count(*) FROM journal_entries where created_by = ?", Integer.class, userId)).isEqualTo(1);
            assertThat(jdbcTemplate.queryForObject("SELECT count(*) FROM idempotency_keys", Integer.class)).isEqualTo(1);
        }

        @Test
        void letsOnlyOneOfTwoConcurrentTransfersOverdrawingTheSameAccountSucceed() throws Exception {
            UUID userId = TestData.insertUser(jdbcTemplate);
            AccountId from = AccountId.of(TestData.insertAccount(jdbcTemplate, userId));
            TestData.insertTopUp(jdbcTemplate, from.value(), "100.00");
            AccountId to = AccountId.of(TestData.insertAccount(jdbcTemplate));
            CountDownLatch start = new CountDownLatch(1);

            Callable<Boolean> transfer80 = () -> {
                start.await();
                try {
                    postingService.createTransfer(UserId.of(userId), UUID.randomUUID(), from, to, "80.00", "rent");
                    return true;
                } catch (InsufficientFundsException e) {
                    return false;
                }
            };

            ExecutorService pool = Executors.newFixedThreadPool(2);
            try {
                Future<Boolean> a = pool.submit(transfer80);
                Future<Boolean> b = pool.submit(transfer80);
                start.countDown();
                List<Boolean> results = List.of(a.get(10, TimeUnit.SECONDS), b.get(10, TimeUnit.SECONDS));
                assertThat(results).containsExactlyInAnyOrder(true, false);
                assertThat(ledgerStore.balanceOf(new Account(from, UserId.of(userId), Currency.EUR))).isEqualTo(Money.of(Currency.EUR, "20.00"));
                assertThat(jdbcTemplate.queryForObject("SELECT COALESCE(SUM(amount), 0) FROM journal_lines", BigDecimal.class)).isZero();
            } finally {
                pool.shutdownNow();
            }

        }
    }
}
