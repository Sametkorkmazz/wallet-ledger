package com.sametkorkmaz.walletledger.ledger.service;

import com.sametkorkmaz.walletledger.TestcontainersConfiguration;
import com.sametkorkmaz.walletledger.ledger.domain.Account;
import com.sametkorkmaz.walletledger.ledger.domain.AccountId;
import com.sametkorkmaz.walletledger.ledger.domain.AccountNotFoundException;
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
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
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
            assertThat(line2Balance).isEqualTo(Money.of(accounts.get(AccountId.of(account2)).currency(), "-100"));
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
            AccountId to = AccountId.of(TestData.insertAccount(jdbcTemplate));
            UUID key = UUID.randomUUID();

            postingService.createTransfer(UserId.of(userId), key, from, to, "10.00", "rent");
            assertThatThrownBy(() -> postingService.createTransfer(UserId.of(userId), key, from, to, "15.00", "rent"))
                    .isInstanceOfSatisfying(IdempotencyKeyReusedException.class, (e) -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.IDEMPOTENCY_KEY_REUSED));

            assertThat(jdbcTemplate.queryForObject("SELECT count(*) FROM journal_entries where created_by = ?", Integer.class, userId)).isEqualTo(1);
        }

    }
}
