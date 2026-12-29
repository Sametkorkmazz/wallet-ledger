package com.sametkorkmaz.walletledger.users.persistence;

import com.sametkorkmaz.walletledger.users.domain.EmailAddress;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class UserEntityTest {
    @Nested
    @DisplayName("Create entity")
    class CreateUserEntity {
        @Test
        void createsEntity() {
            UserEntity userEntity = new UserEntity(new EmailAddress("ann@x.com"), "test");
            assertThat(userEntity.getEmail()).isEqualTo("ann@x.com");
            assertThat(userEntity.getPasswordHash()).isEqualTo("test");
        }

        @Test
        void rejectsNullEmail() {
            assertThatThrownBy(() -> new UserEntity(null, "test"))
                    .isInstanceOf(NullPointerException.class)
                    .hasMessageContaining("email must not be null");
        }

        @Test
        void rejectsNullPasswordHash() {
            assertThatThrownBy(() -> new UserEntity(new EmailAddress("ann@x.com"), null))
                    .isInstanceOf(NullPointerException.class)
                    .hasMessageContaining("passwordHash must not be null");
        }
    }
}
