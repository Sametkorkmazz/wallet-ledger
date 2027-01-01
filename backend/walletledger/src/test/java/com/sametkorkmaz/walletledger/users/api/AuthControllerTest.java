package com.sametkorkmaz.walletledger.users.api;

import com.sametkorkmaz.walletledger.shared.config.ProblemAuthenticationEntryPoint;
import com.sametkorkmaz.walletledger.shared.config.SecurityConfig;
import com.sametkorkmaz.walletledger.users.domain.EmailAddress;
import com.sametkorkmaz.walletledger.users.domain.InvalidCredentialsException;
import com.sametkorkmaz.walletledger.users.service.LoginService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;

@WebMvcTest(AuthController.class)
@Import({SecurityConfig.class, ProblemAuthenticationEntryPoint.class})
class AuthControllerTest {
    private static final String JWT = "test";
    @Autowired
    MockMvcTester mvc;
    @MockitoBean
    JwtDecoder jwtDecoder;
    @MockitoBean
    LoginService loginService;

    private static String readRequest(String name) throws IOException {
        return new ClassPathResource("requests/" + name).getContentAsString(StandardCharsets.UTF_8);
    }

    private MvcTestResult postLogin(String body) {
        return mvc.post().uri("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body)
                .exchange();
    }

    @Nested
    @DisplayName("POST /login")
    class Login {
        @Test
        void returns200AndAccessToken() throws IOException {
            given(loginService.login(any(), any())).willReturn(JWT);

            MvcTestResult result = postLogin(readRequest("login.json"));

            assertThat(result).hasStatus(HttpStatus.OK);
            assertThat(result).bodyJson().extractingPath("$.accessToken").isEqualTo(JWT);
        }

        @Test
        void convertsEmailToLowerCaseAndForwardsToService() {
            given(loginService.login(any(), any())).willReturn(JWT);

            postLogin("""
                    {
                    "email": "Ann@X.com",
                    "password": "test123456"
                    }
                    
                    """);
            ArgumentCaptor<EmailAddress> emailAddressArgumentCaptor = ArgumentCaptor.forClass(EmailAddress.class);
            then(loginService).should().login(emailAddressArgumentCaptor.capture(), eq("test123456"));
            assertThat(emailAddressArgumentCaptor.getValue()).isEqualTo(new EmailAddress("ann@x.com"));
        }

        @Test
        void returns401WhenCredentialsAreInvalid() throws IOException {
            given(loginService.login(any(), any())).willThrow(new InvalidCredentialsException());

            MvcTestResult result = postLogin(readRequest("login.json"));

            assertThat(result).hasStatus(HttpStatus.UNAUTHORIZED);
            assertThat(result).hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
            assertThat(result).bodyJson().extractingPath("$.errorCode").isEqualTo("USERS-401-001");
        }

        @Test
        void returns400WhenFieldsAreMissing() {
            MvcTestResult result = postLogin("""
                    {
                    }
                    """);

            assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
            assertThat(result).hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
            assertThat(result).bodyJson().extractingPath("$.errorCode").isEqualTo("REQUEST-400-004");
            then(loginService).shouldHaveNoInteractions();
        }
    }
}
