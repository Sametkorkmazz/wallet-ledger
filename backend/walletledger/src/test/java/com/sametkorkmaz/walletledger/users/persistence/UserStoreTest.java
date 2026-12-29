package com.sametkorkmaz.walletledger.users.persistence;

import com.sametkorkmaz.walletledger.TestcontainersConfiguration;
import com.sametkorkmaz.walletledger.shared.domain.UserId;
import com.sametkorkmaz.walletledger.users.domain.EmailAddress;
import com.sametkorkmaz.walletledger.users.domain.EmailAlreadyRegisteredException;
import com.sametkorkmaz.walletledger.users.domain.User;
import com.sametkorkmaz.walletledger.users.domain.UsersErrorCode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@Import({UserStore.class, TestcontainersConfiguration.class})
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class UserStoreTest {
    private static final String PASSWORD_HASH = "test";
    private static final EmailAddress EMAIL_ADDRESS = new EmailAddress("ann@x.com");

    @Autowired
    UserStore userStore;
    @Autowired
    JdbcTemplate jdbcTemplate;
    @Autowired
    TestEntityManager testEntityManager;

    @Nested
    @DisplayName("Save user")
    class SaveUser {
        @Test
        void savesUser() {
            UserId saved = userStore.save(EMAIL_ADDRESS, PASSWORD_HASH);
            assertThat(jdbcTemplate.queryForObject("SELECT count(*) FROM users WHERE id = ?", Integer.class, saved.value()))
                    .isEqualTo(1);
        }

        @Test
        void rejectsNullPasswordHash() {
            assertThatThrownBy(() -> userStore.save(EMAIL_ADDRESS, null))
                    .isInstanceOf(NullPointerException.class)
                    .hasMessageContaining("passwordHash must not be null");
        }

        @Test
        void rejectsDuplicateEmail() {
            userStore.save(EMAIL_ADDRESS, "test1");
            assertThatThrownBy(() -> userStore.save(EMAIL_ADDRESS, "test2"))
                    .isInstanceOfSatisfying(EmailAlreadyRegisteredException.class,
                            ex -> assertThat(ex.getErrorCode()).isEqualTo(UsersErrorCode.EMAIL_ALREADY_REGISTERED));
        }

        @Test
        void keepsOriginalExceptionWhenPasswordHashIsTooLong() {
            assertThatThrownBy(() -> userStore.save(new EmailAddress("ann@x.com"), "a".repeat(256)))
                    .isInstanceOf(DataIntegrityViolationException.class);
        }
    }

    @Nested
    @DisplayName("Find by email")
    class FindByEmail {
        @Test
        void findsUserWhenEmailCaseDiffers() {
            UserId savedId = userStore.save(new EmailAddress(" Ann@X.com "), PASSWORD_HASH);
            testEntityManager.clear();
            Optional<User> found = userStore.findByEmail(new EmailAddress("ann@x.com"));
            assertThat(found).isPresent();
            User user = found.get();
            assertThat(user.email().email()).isEqualTo("ann@x.com");
            assertThat(user.id()).isEqualTo(savedId);
            assertThat(user.passwordHash()).isEqualTo(PASSWORD_HASH);
        }

        @Test
        void returnsEmptyWhenNotFound() {
            userStore.save(new EmailAddress("ann@x.com"), PASSWORD_HASH);
            testEntityManager.clear();
            Optional<User> empty = userStore.findByEmail(new EmailAddress("test@x.com"));
            assertThat(empty).isEmpty();
        }
    }
}
