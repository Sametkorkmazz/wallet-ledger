package com.sametkorkmaz.walletledger.users.service;

import com.sametkorkmaz.walletledger.shared.domain.UserId;
import com.sametkorkmaz.walletledger.users.config.PasswordConfig;
import com.sametkorkmaz.walletledger.users.domain.EmailAddress;
import com.sametkorkmaz.walletledger.users.domain.InvalidCredentialsException;
import com.sametkorkmaz.walletledger.users.domain.User;
import com.sametkorkmaz.walletledger.users.domain.UsersErrorCode;
import com.sametkorkmaz.walletledger.users.persistence.UserStore;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;

@ExtendWith(MockitoExtension.class)
class LoginServiceTest {
    private final EmailAddress EMAIL_ADDRESS = new EmailAddress("ann@x.com");
    private final String RAW_PASSWORD = "test123456";

    @Mock
    UserStore userStore;
    @Spy
    PasswordEncoder passwordEncoder = new PasswordConfig().passwordEncoder();
    private final User USER = new User(UserId.of(UUID.randomUUID()), EMAIL_ADDRESS, passwordEncoder.encode("test123456"));

    @Mock
    TokenIssuer tokenIssuer;
    @InjectMocks
    LoginService loginService;

    @Test
    void returnsTokenForValidCredentials() {
        given(userStore.findByEmail(EMAIL_ADDRESS)).willReturn(Optional.of(USER));
        given(tokenIssuer.issue(USER.id())).willReturn("test");
        String token = loginService.login(EMAIL_ADDRESS, RAW_PASSWORD);
        assertThat(token).isNotEmpty().isEqualTo("test");
    }

    @Test
    void throwsInvalidCredentialsForWrongPassword() {
        given(userStore.findByEmail(EMAIL_ADDRESS)).willReturn(Optional.of(USER));
        assertThatThrownBy(() -> loginService.login(EMAIL_ADDRESS, "wrong_password"))
                .isInstanceOfSatisfying(InvalidCredentialsException.class, ex -> assertThat(ex.getErrorCode()).isEqualTo(UsersErrorCode.INVALID_CREDENTIALS));
        then(tokenIssuer).shouldHaveNoInteractions();
    }

    @Test
    void throwsInvalidCredentialsForUnknownEmail() {
        given(userStore.findByEmail(new EmailAddress("unknown@x.com"))).willReturn(Optional.empty());
        assertThatThrownBy(() -> loginService.login(new EmailAddress("unknown@x.com"), RAW_PASSWORD))
                .isInstanceOfSatisfying(InvalidCredentialsException.class, ex -> assertThat(ex.getErrorCode()).isEqualTo(UsersErrorCode.INVALID_CREDENTIALS));
        then(tokenIssuer).shouldHaveNoInteractions();
        then(passwordEncoder).should().matches(any(), any());
    }
}
