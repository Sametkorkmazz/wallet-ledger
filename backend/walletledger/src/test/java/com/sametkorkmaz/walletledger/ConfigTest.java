package com.sametkorkmaz.walletledger;

import com.zaxxer.hikari.HikariDataSource;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

import javax.sql.DataSource;

import static org.assertj.core.api.Assertions.assertThat;

@Import(TestcontainersConfiguration.class)
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class ConfigTest {

    @Autowired
    JdbcTemplate jdbcTemplate;
    @Autowired
    DataSource dataSource;

    @Nested
    @DisplayName("Application yml")
    class ApplicationYml {
        @Test
        void lockTimeoutReturns5s() {
            String timeout = jdbcTemplate.queryForObject("SHOW lock_timeout", String.class);
            assertThat(timeout).isEqualTo("5s");
        }

        @Test
        void statementTimeoutReturns15s() {
            String timeout = jdbcTemplate.queryForObject("SHOW statement_timeout", String.class);
            assertThat(timeout).isEqualTo("15s");
        }

        @Test
        void idleInTransactionSessionTimeoutReturns30s() {
            String timeout = jdbcTemplate.queryForObject("SHOW idle_in_transaction_session_timeout", String.class);
            assertThat(timeout).isEqualTo("30s");
        }

        @Test
        void hikariConnectionTimeoutIs3000MsAndMaximumPoolSizeIs10() {
            HikariDataSource hikari = (HikariDataSource) dataSource;
            assertThat(hikari.getConnectionTimeout()).isEqualTo(3000);
            assertThat(hikari.getMaximumPoolSize()).isEqualTo(10);
        }
    }
}
