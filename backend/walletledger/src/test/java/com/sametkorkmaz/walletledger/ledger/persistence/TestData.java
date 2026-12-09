package com.sametkorkmaz.walletledger.ledger.persistence;

import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.util.UUID;

public final class TestData {
    private TestData() {
    }

    public static void cleanTables(JdbcTemplate jdbcTemplate) {
        jdbcTemplate.execute("""
                SET session_replication_role = replica;
                TRUNCATE idempotency_keys, journal_lines, journal_entries, accounts, users;
                SET session_replication_role = origin;
                """);
    }

    public static UUID insertUser(JdbcTemplate jdbcTemplate) {
        return jdbcTemplate.queryForObject("INSERT INTO users (email, password_hash) values (?,'test123') RETURNING ID",
                UUID.class, UUID.randomUUID() + "@test.com");
    }

    /**
     * Hardcodes currency EUR
     */
    public static UUID insertAccount(JdbcTemplate jdbcTemplate) {
        UUID userId = insertUser(jdbcTemplate);
        return jdbcTemplate.queryForObject("INSERT INTO accounts (user_id, currency) VALUES  (?,'EUR') RETURNING id", UUID.class, userId);
    }

    public static UUID insertAccount(JdbcTemplate jdbcTemplate, UUID userId) {
        return jdbcTemplate.queryForObject("INSERT INTO accounts (user_id, currency) VALUES  (?,'EUR') RETURNING id", UUID.class, userId);
    }

    public static void insertTopUp(JdbcTemplate jdbcTemplate, UUID accountId, String amount) {
        UUID topUp;
        if (jdbcTemplate.queryForObject("SELECT count(*) FROM accounts WHERE user_id IS NULL AND currency = 'EUR'", Integer.class) == 0) {
            topUp = insertAccount(jdbcTemplate, null);
        } else {
            topUp = jdbcTemplate.queryForObject("SELECT id FROM accounts WHERE user_id IS NULL AND currency = 'EUR'", UUID.class);
        }

        UUID entryId = jdbcTemplate.queryForObject("INSERT INTO journal_entries (description, entry_type) VALUES  " +
                "('TOP_UP','TOP_UP') RETURNING id", UUID.class);
        jdbcTemplate.update("""
                INSERT INTO journal_lines (account_id, entry_id, amount) VALUES
                (?, ?, ?), (?,?,?)
                """, accountId, entryId, new BigDecimal(amount), topUp, entryId, new BigDecimal(amount).negate());
    }

    public static UUID insertEntry(JdbcTemplate jdbcTemplate) {
        return jdbcTemplate.queryForObject("INSERT INTO journal_entries (description, entry_type) VALUES  ('test', 'TRANSFER') RETURNING id", UUID.class);
    }
}
