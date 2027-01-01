package com.sametkorkmaz.walletledger.shared.api;

import com.sametkorkmaz.walletledger.RequestFiles;
import com.sametkorkmaz.walletledger.shared.config.ProblemAuthenticationEntryPoint;
import com.sametkorkmaz.walletledger.shared.config.SecurityConfig;
import com.sametkorkmaz.walletledger.users.api.UserController;
import com.sametkorkmaz.walletledger.users.domain.EmailAlreadyRegisteredException;
import com.sametkorkmaz.walletledger.users.service.SignUpService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import java.io.IOException;
import java.lang.reflect.RecordComponent;
import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;

@WebMvcTest(UserController.class)
@Import({SecurityConfig.class, ProblemAuthenticationEntryPoint.class})
class ApiProblemTest {

    @MockitoBean
    JwtDecoder jwtDecoder;
    @Autowired
    private MockMvcTester mvc;
    @MockitoBean
    private SignUpService signUpService;

    private static String[] fieldsOf(Class<? extends Record> type) {
        return Arrays.stream(type.getRecordComponents())
                .map(RecordComponent::getName)
                .toArray(String[]::new);
    }

    @Test
    void validationErrorHasExactlyTheDocumentedFields() {
        MvcTestResult result = mvc.post().uri("/api/v1/users")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}")
                .exchange();

        assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
        assertThat(result).bodyJson().extractingPath("$")
                .asMap().containsOnlyKeys(fieldsOf(ApiProblem.class));
        assertThat(result).bodyJson().extractingPath("$.fieldErrors[0]")
                .asMap().containsOnlyKeys(fieldsOf(ApiProblem.FieldError.class));
    }

    @Test
    void otherErrorsHaveNoFieldErrors() throws IOException {
        given(signUpService.signUp(any(), any())).willThrow(new EmailAlreadyRegisteredException());

        MvcTestResult result = mvc.post().uri("/api/v1/users")
                .contentType(MediaType.APPLICATION_JSON)
                .content(RequestFiles.readRequest("sign-up.json"))
                .exchange();

        assertThat(result).hasStatus(HttpStatus.CONFLICT);
        assertThat(result).bodyJson().doesNotHavePath("$.fieldErrors");
    }
}
