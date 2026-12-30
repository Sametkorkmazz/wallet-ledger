package com.sametkorkmaz.walletledger.users.service;

import com.sametkorkmaz.walletledger.shared.domain.UserId;
import com.sametkorkmaz.walletledger.users.domain.EmailAddress;
import com.sametkorkmaz.walletledger.users.domain.Password;
import com.sametkorkmaz.walletledger.users.persistence.UserStore;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;

@ExtendWith(MockitoExtension.class)
class SignUpServiceTest {
    @Mock
    UserStore userStore;
    @Spy
    PasswordEncoder passwordEncoder = PasswordEncoderFactories.createDelegatingPasswordEncoder();
    @InjectMocks
    SignUpService signUpService;

    @Nested
    @DisplayName("Sign up")
    class SignUp {
        @Test
        void returnsIdOfSavedUser() {
            UserId savedId = UserId.of(UUID.randomUUID());
            given(userStore.save(any(), any())).willReturn(savedId);

            UserId returned = signUpService.signUp(new EmailAddress("ann@x.com"), new Password("test123456"));

            assertThat(returned).isEqualTo(savedId);
        }

        @Test
        void savesHashInsteadOfPlainPassword() {
            given(userStore.save(any(), any())).willReturn(UserId.of(UUID.randomUUID()));

            String password = "test123456";
            signUpService.signUp(new EmailAddress("ann@x.com"), new Password(password));

            ArgumentCaptor<String> passwordHashCaptor = ArgumentCaptor.forClass(String.class);
            then(userStore).should().save(eq(new EmailAddress("ann@x.com")), passwordHashCaptor.capture());
            assertThat(passwordHashCaptor.getValue()).isNotEqualTo(password);
            assertThat(passwordEncoder.matches(password, passwordHashCaptor.getValue())).isTrue();
        }
    }
}
