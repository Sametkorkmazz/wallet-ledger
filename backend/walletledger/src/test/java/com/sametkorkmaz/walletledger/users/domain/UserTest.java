package com.sametkorkmaz.walletledger.users.domain;

import com.sametkorkmaz.walletledger.shared.domain.UserId;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class UserTest {

    @Nested
    @DisplayName("Create user")
    class CreateUser {
        @Test
        void rejectsNullId() {
            assertThatThrownBy(() -> new User(null, new EmailAddress("ann@x.com"), "test123"))
                    .isInstanceOf(NullPointerException.class)
                    .hasMessageContaining("id must not be null");
        }

        @Test
        void rejectsNullEmail() {
            assertThatThrownBy(() -> new User(UserId.of(UUID.randomUUID()), null, "test123"))
                    .isInstanceOf(NullPointerException.class)
                    .hasMessageContaining("email must not be null");
        }

        @Test
        void rejectsNullPasswordHash() {
            assertThatThrownBy(() -> new User(UserId.of(UUID.randomUUID()), new EmailAddress("ann@x.com"), null))
                    .isInstanceOf(NullPointerException.class)
                    .hasMessageContaining("passwordHash must not be null");
        }
    }

    @Nested
    @DisplayName("To string")
    class ToString {
        @Test
        void doesNotIncludePersonalData() {
            UserId userId = UserId.of(UUID.randomUUID());
            User user = new User(userId, new EmailAddress("ann@x.com"), "test123");
            assertThat(user.toString()).doesNotContain("ann@x.com", "test123")
                    .contains(userId.toString());
        }
    }
}
