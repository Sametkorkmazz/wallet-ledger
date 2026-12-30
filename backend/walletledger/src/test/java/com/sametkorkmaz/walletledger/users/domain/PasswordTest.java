package com.sametkorkmaz.walletledger.users.domain;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

class PasswordTest {
    @Nested
    @DisplayName("Password")
    class PasswordValue {
        @ParameterizedTest
        @ValueSource(strings = {"test123456", "     1      ", "12345678910"})
        void acceptsValidFormats(String value) {
            assertDoesNotThrow(() -> new Password(value));
        }

        @Test
        void differentCasePasswordsAreDifferent() {
            Password lower = new Password("chimpanzee");
            Password upper = new Password("CHIMPANZEE");
            assertThat(lower).isNotEqualTo(upper);
        }

        @Test
        void rejectsNullPassword() {
            assertThatThrownBy(() -> new Password(null)).isInstanceOf(NullPointerException.class)
                    .hasMessageContaining("value must not be null");
        }

        @Test
        void rejectsUnder10Characters() {
            assertThatThrownBy(() -> new Password("a".repeat(9))).isInstanceOfSatisfying(InvalidPasswordException.class,
                            ex -> assertThat(ex.getErrorCode()).isEqualTo(UsersErrorCode.INVALID_PASSWORD))
                    .hasMessageContaining("Password must be at least 10 characters");
        }

        @Test
        void accepts10Characters() {
            assertDoesNotThrow(() -> new Password("a".repeat(10)));
        }


        @Test
        void rejectsOver72Bytes() {
            assertThatThrownBy(() -> new Password("ş".repeat(36) + "a")).isInstanceOfSatisfying(InvalidPasswordException.class,
                            ex -> assertThat(ex.getErrorCode()).isEqualTo(UsersErrorCode.INVALID_PASSWORD))
                    .hasMessageContaining("Password is too long");
        }

        @Test
        void accepts72Bytes() {
            assertDoesNotThrow(() -> new Password("ş".repeat(36)));
        }

        @Test
        void keepsSpacesOnBothEnds() {
            Password password = new Password("   123456   ");
            assertThat(password.value()).isEqualTo("   123456   ");
        }
    }

    @Nested
    @DisplayName("To string")
    class ToString {
        @Test
        void doesNotIncludePassword() {
            String value = "test123456";
            Password password = new Password(value);
            assertThat(password.toString()).doesNotContain(value);
        }
    }
}
