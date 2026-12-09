package com.sametkorkmaz.walletledger.ledger.service;

import com.sametkorkmaz.walletledger.ledger.domain.Account;
import com.sametkorkmaz.walletledger.ledger.domain.AccountId;
import com.sametkorkmaz.walletledger.ledger.domain.AccountNotFoundException;
import com.sametkorkmaz.walletledger.ledger.domain.EntryId;
import com.sametkorkmaz.walletledger.ledger.domain.EntryType;
import com.sametkorkmaz.walletledger.ledger.domain.LedgerEntry;
import com.sametkorkmaz.walletledger.ledger.domain.LedgerLine;
import com.sametkorkmaz.walletledger.ledger.domain.Money;
import com.sametkorkmaz.walletledger.ledger.domain.UserId;
import com.sametkorkmaz.walletledger.ledger.persistence.AccountStore;
import com.sametkorkmaz.walletledger.ledger.persistence.IdempotencyStore;
import com.sametkorkmaz.walletledger.ledger.persistence.LedgerStore;
import com.sametkorkmaz.walletledger.ledger.persistence.StoredKey;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.CannotAcquireLockException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PostingService {

    private final LedgerStore ledgerStore;
    private final AccountStore accountStore;
    private final IdempotencyStore idempotencyStore;
    private final ObjectMapper objectMapper;

    /**
     * Internal posting with no idempotency check. Client-facing operations need their own idempotent method (ADR 2).
     */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public UUID postLedger(String description, EntryType entryType, List<LineRequest> lineRequests) {
        Set<AccountId> accountIds = lineRequests.stream().map(LineRequest::accountId).collect(Collectors.toSet());
        Map<AccountId, Account> accounts = getAccounts(accountIds);
        List<LedgerLine> lines = new ArrayList<>();
        for (LineRequest lineRequest : lineRequests) {
            LedgerLine line = new LedgerLine(lineRequest.accountId(),
                    new Money(accounts.get(lineRequest.accountId()).currency(), lineRequest.amount()));
            lines.add(line);
        }
        LedgerEntry entry = LedgerEntry.of(description, entryType, null, lines);
        lockAndCheckFunds(accounts, entry.lines());
        return ledgerStore.saveEntry(entry).value();
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public TransferResult createTransfer(UserId userId, UUID idempotencyKey, AccountId from, AccountId to, String amount, String description) {
        Map<AccountId, Account> accounts = getAccounts(List.of(from, to));
        Money transferAmount = Money.of(accounts.get(from).currency(), amount);
        String requestHash = TransferFingerprint.hashRequest(from, to, transferAmount, description);
        boolean isNewKey;
        try {
            isNewKey = idempotencyStore.tryInsert(userId, idempotencyKey, requestHash);
        } catch (CannotAcquireLockException e) {
            throw new IdempotencyRequestInProgressException("A request with this Idempotency-Key is still being processed. Retry later");
        }
        if (!isNewKey) {
            StoredKey storedKey = idempotencyStore.find(userId, idempotencyKey).orElseThrow(IllegalStateException::new);
            if (!storedKey.requestHash().equals(requestHash)) {
                throw new IdempotencyKeyReusedException("This Idempotency-Key was already used with a different request. Use a new key");
            }
            return new TransferResult(storedKey.entryId(), true);
        }
        LedgerEntry entry = LedgerEntry.transfer(userId, accounts.get(from), accounts.get(to), transferAmount, description);
        lockAndCheckFunds(accounts, entry.lines());
        EntryId entryId = ledgerStore.saveEntry(entry);
        idempotencyStore.complete(userId, idempotencyKey, entryId, HttpStatus.CREATED.value(), objectMapper.writeValueAsString(Map.of("entryId", entryId.value())));
        return new TransferResult(entryId, false);
    }

    private void lockAndCheckFunds(Map<AccountId, Account> accounts, List<LedgerLine> lines) {
        List<AccountId> userAccountIds = accounts.values().stream()
                .filter(Account::isUserAccount).map(Account::id).toList();
        accountStore.lockByIds(userAccountIds);
        for (LedgerLine line : lines) {
            Account account = accounts.get(line.accountId());
            if (!account.isUserAccount() || line.amount().isPositive()) {
                continue;
            }
            Money balance = ledgerStore.balanceOf(account);
            if (balance.add(line.amount()).isNegative()) {
                throw new InsufficientFundsException("Insufficient funds");
            }
        }
    }

    private Map<AccountId, Account> getAccounts(Collection<AccountId> ids) {
        Map<AccountId, Account> accounts = accountStore.findByIds(ids);
        Set<AccountId> missingIds = new HashSet<>(ids);
        missingIds.removeAll(accounts.keySet());
        if (!missingIds.isEmpty()) {
            throw new AccountNotFoundException(missingIds);
        }
        return accounts;
    }
}
