package com.sametkorkmaz.walletledger.users.api;

import com.sametkorkmaz.walletledger.shared.config.ProblemAuthenticationEntryPoint;
import com.sametkorkmaz.walletledger.shared.config.SecurityConfig;
import com.sametkorkmaz.walletledger.shared.domain.UserId;
import com.sametkorkmaz.walletledger.users.domain.EmailAddress;
import com.sametkorkmaz.walletledger.users.domain.EmailAlreadyRegisteredException;
import com.sametkorkmaz.walletledger.users.domain.Password;
import com.sametkorkmaz.walletledger.users.service.SignUpService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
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
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;

@WebMvcTest(UserController.class)
@Import({SecurityConfig.class, ProblemAuthenticationEntryPoint.class})
class UserControllerTest {
    private static final UserId USER = UserId.of(UUID.randomUUID());
    @MockitoBean
    JwtDecoder jwtDecoder;
    @Autowired
    private MockMvcTester mvc;
    @MockitoBean
    private SignUpService signUpService;

    private static String readRequest(String name) throws IOException {
        return new ClassPathResource("requests/" + name).getContentAsString(StandardCharsets.UTF_8);
    }

    private MvcTestResult postSignUp(String body) {
        return mvc.post().uri("/api/v1/users")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body)
                .exchange();
    }

    @Nested
    @DisplayName("POST /users")
    class SignUp {
        @Test
        void returns201WithLocationAndUserId() throws IOException {
            given(signUpService.signUp(any(), any())).willReturn(USER);

            MvcTestResult result = postSignUp(readRequest("sign-up.json"));

            assertThat(result).hasStatus(HttpStatus.CREATED);
            assertThat(result).headers().hasValue("Location", "http://localhost/api/v1/users/" + USER);
            assertThat(result).bodyJson().extractingPath("$.userId").isEqualTo(USER.toString());
        }

        @Test
        void passesRequestValuesToService() {
            given(signUpService.signUp(any(), any())).willReturn(USER);

            postSignUp("""
                    {
                    "email": " Ann@X.com ",
                    "password": "test123456"
                    }
                    """);

            then(signUpService).should().signUp(new EmailAddress("ann@x.com"), new Password("test123456"));
        }

        @Test
        void returns400WhenFieldsAreMissing() {
            MvcTestResult result = postSignUp("{}");

            assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
            assertThat(result).hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
            assertThat(result).bodyJson().extractingPath("$.errorCode").isEqualTo("REQUEST-400-004");
            assertThat(result).bodyJson().extractingPath("$.fieldErrors[*].field").asArray().containsExactlyInAnyOrder("email", "password");
        }

        @Test
        void returns409WhenEmailIsAlreadyRegistered() throws IOException {
            given(signUpService.signUp(any(), any())).willThrow(new EmailAlreadyRegisteredException());

            MvcTestResult result = postSignUp(readRequest("sign-up.json"));

            assertThat(result).hasStatus(HttpStatus.CONFLICT);
            assertThat(result).hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
            assertThat(result).bodyJson().extractingPath("$.errorCode").isEqualTo("USERS-409-001");
            assertThat(result).bodyJson().extractingPath("$.detail").isEqualTo("Email is already used");
        }

        @Test
        void returns422WhenEmailIsInvalid() {
            MvcTestResult result = postSignUp("""
                    {
                    "email": "annnx.com",
                    "password": "test123456"
                    }
                    """);

            assertThat(result).hasStatus(HttpStatus.UNPROCESSABLE_CONTENT);
            assertThat(result).hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
            assertThat(result).bodyJson().extractingPath("$.errorCode").isEqualTo("USERS-422-001");
            assertThat(result).bodyJson().extractingPath("$.detail").isEqualTo("Email format is invalid");
            then(signUpService).shouldHaveNoInteractions();
        }

        @Test
        void returns422WhenPasswordIsTooShort() {
            MvcTestResult result = postSignUp("""
                    {
                    "email": "ann@x.com",
                    "password": "short-pw"
                    }
                    """);

            assertThat(result).hasStatus(HttpStatus.UNPROCESSABLE_CONTENT);
            assertThat(result).hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
            assertThat(result).bodyJson().extractingPath("$.errorCode").isEqualTo("USERS-422-002");
            assertThat(result).bodyJson().extractingPath("$.detail").isEqualTo("Password must be at least 10 characters");
            assertThat(result).bodyText().doesNotContain("short-pw");
            then(signUpService).shouldHaveNoInteractions();
        }
    }
}
