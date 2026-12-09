package com.sametkorkmaz.walletledger;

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
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
class LedgerConstraintsIntegrationTest {

    @Autowired
    TransactionTemplate transactionTemplate;
    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    public void cleanTables() {
        TestData.cleanTables(jdbcTemplate);
    }

    private void insertLine(UUID accountId, UUID entryId, String amount) {
        jdbcTemplate.update("INSERT INTO journal_lines (account_id, entry_id, amount) VALUES (?, ?, ?)", accountId, entryId, new BigDecimal(amount));
    }

    @Nested
    @DisplayName("Append only")
    class AppendOnly {
        @Test
        void rejectsUpdateOfJournalLine() {
            UUID userId = TestData.insertUser(jdbcTemplate);
            UUID accountId = TestData.insertAccount(jdbcTemplate, userId);
            TestData.insertTopUp(jdbcTemplate, accountId, "10.00");
            assertThatThrownBy(() -> jdbcTemplate.update("UPDATE journal_lines SET amount = 100"))
                    .hasStackTraceContaining("append-only");
        }

        @Test
        void rejectsDeleteOfJournalEntry() {
            UUID userId = TestData.insertUser(jdbcTemplate);
            UUID accountId = TestData.insertAccount(jdbcTemplate, userId);
            TestData.insertTopUp(jdbcTemplate, accountId, "10.00");
            assertThatThrownBy(() -> jdbcTemplate.update("DELETE FROM journal_entries"))
                    .hasStackTraceContaining("append-only");
        }

        @Test
        void rejectsTruncateOfJournalLines() {
            UUID userId = TestData.insertUser(jdbcTemplate);
            UUID accountId = TestData.insertAccount(jdbcTemplate, userId);
            TestData.insertTopUp(jdbcTemplate, accountId, "10.00");
            assertThatThrownBy(() -> jdbcTemplate.update("TRUNCATE journal_lines"))
                    .hasStackTraceContaining("append-only");
        }
    }

    @Nested
    @DisplayName("Balanced")
    class Balanced {
        @Test
        void rejectsEntryWithSingleLine() {
            assertThatThrownBy(() -> transactionTemplate.executeWithoutResult(
                    s -> {
                        UUID userId = TestData.insertUser(jdbcTemplate);
                        UUID accountId = TestData.insertAccount(jdbcTemplate, userId);
                        UUID entry = TestData.insertEntry(jdbcTemplate);
                        insertLine(accountId, entry, "10");
                    }))
                    .hasStackTraceContaining("has fewer than 2 lines");
        }

        @Test
        void rejectsEntryThatDoesNotSumToZero() {
            assertThatThrownBy(() -> transactionTemplate.executeWithoutResult(
                    s -> {
                        UUID accountId1 = TestData.insertAccount(jdbcTemplate);
                        UUID accountId2 = TestData.insertAccount(jdbcTemplate);
                        UUID entry = TestData.insertEntry(jdbcTemplate);
                        insertLine(accountId1, entry, "10");
                        insertLine(accountId2, entry, "-9");
                    }))
                    .hasStackTraceContaining("does not balance");
        }

        @Test
        void rejectsEntryBalancedAcrossCurrenciesOnly() {
            assertThatThrownBy(() -> transactionTemplate.executeWithoutResult(
                    s -> {
                        UUID eur = TestData.insertAccount(jdbcTemplate);
                        UUID userId = TestData.insertUser(jdbcTemplate);
                        UUID usd = jdbcTemplate.queryForObject("INSERT INTO accounts (user_id, currency) VALUES  (?,'USD') RETURNING id", UUID.class, userId);
                        UUID entry = TestData.insertEntry(jdbcTemplate);
                        insertLine(eur, entry, "10");
                        insertLine(usd, entry, "-10");
                    }))
                    .hasStackTraceContaining("does not balance");
        }

        @Test
        void acceptsBalancedEntry() {
            UUID entry = transactionTemplate.execute(
                    s -> {
                        UUID accountId1 = TestData.insertAccount(jdbcTemplate);
                        UUID accountId2 = TestData.insertAccount(jdbcTemplate);
                        UUID entryId = TestData.insertEntry(jdbcTemplate);
                        insertLine(accountId1, entryId, "10");
                        insertLine(accountId2, entryId, "-10");
                        return entryId;
                    });
            int count = jdbcTemplate.queryForObject("SELECT count(*) FROM journal_lines WHERE entry_id = ?", Integer.class, entry);
            assertThat(count).isEqualTo(2);
        }

        @Test
        void savesNothingWhenCommitFails() {
            assertThatThrownBy(() -> transactionTemplate.executeWithoutResult(
                    s -> {
                        UUID accountId1 = TestData.insertAccount(jdbcTemplate);
                        UUID accountId2 = TestData.insertAccount(jdbcTemplate);
                        UUID entry = TestData.insertEntry(jdbcTemplate);
                        insertLine(accountId1, entry, "10");
                        insertLine(accountId2, entry, "-9");
                    }))
                    .hasStackTraceContaining("does not balance");
            assertThat(jdbcTemplate.queryForObject("SELECT count(*) FROM journal_lines", Integer.class)).isZero();
            assertThat(jdbcTemplate.queryForObject("SELECT count(*) FROM journal_entries", Integer.class)).isZero();
        }
    }
}
