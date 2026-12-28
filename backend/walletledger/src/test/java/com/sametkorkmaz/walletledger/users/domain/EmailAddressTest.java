package com.sametkorkmaz.walletledger.users.domain;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

class EmailAddressTest {

    @Nested
    @DisplayName("Email")
    class EmailField {

        @ParameterizedTest
        @ValueSource(strings = {"ann.lee@x.com", "ann+test@x.com", "acc@x.com.tr"})
        void acceptsValidFormats(String email) {
            assertDoesNotThrow(() -> new EmailAddress(email));
        }

        @Test
        void differentCaseEmailsAreEqual() {
            EmailAddress email1 = new EmailAddress(" Ann@X.com ");
            EmailAddress email2 = new EmailAddress("ann@x.com");
            assertThat(email1).isEqualTo(email2);
        }

        @Test
        void lowerCasesTheSameWayOnATurkishMachine() {
            Locale original = Locale.getDefault();
            try {
                Locale.setDefault(Locale.forLanguageTag("tr-TR"));
                assertThat(new EmailAddress("IRMAK@X.COM").email()).isEqualTo("irmak@x.com");
            } finally {
                Locale.setDefault(original);
            }
        }

        @Test
        void rejectsNullEmail() {
            assertThatThrownBy(() -> new EmailAddress(null)).isInstanceOf(NullPointerException.class);
        }

        @ParameterizedTest
        @ValueSource(strings = {"@x.com", "@@.c", "annx.com"})
        void rejectsInvalidFormats(String email) {
            assertThatThrownBy(() -> new EmailAddress(email))
                    .isInstanceOfSatisfying(InvalidEmailException.class, ex -> assertThat(ex.getErrorCode()).isEqualTo(UsersErrorCode.INVALID_EMAIL));

        }

        @Test
        void rejectsOver255Characters() {
            assertThatThrownBy(() -> new EmailAddress("a".repeat(250) + "@x.com"))
                    .isInstanceOfSatisfying(InvalidEmailException.class, ex -> assertThat(ex.getErrorCode()).isEqualTo(UsersErrorCode.INVALID_EMAIL));
        }

        @Test
        void accepts255Characters() {
            EmailAddress email = new EmailAddress("a".repeat(249) + "@x.com");
            assertThat(email.email()).hasSize(255);
        }
    }
}
