package com.sametkorkmaz.walletledger;

import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

@Import(TestcontainersConfiguration.class)
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class ConfigTest {

    @Autowired
    JdbcTemplate jdbcTemplate;

    @Nested
    @DisplayName("Application yml")
    class ApplicationYml {
        @Test
        void lockTimeoutReturns5s() {
            String timeout = jdbcTemplate.queryForObject("SHOW lock_timeout ", String.class);
            Assertions.assertThat(timeout).isEqualTo("5s");
        }
    }
}
