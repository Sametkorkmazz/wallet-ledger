package com.sametkorkmaz.walletledger.ledger.api;

import com.sametkorkmaz.walletledger.ledger.domain.AccountId;
import com.sametkorkmaz.walletledger.ledger.domain.AccountNotFoundException;
import com.sametkorkmaz.walletledger.ledger.domain.EntryId;
import com.sametkorkmaz.walletledger.ledger.domain.LedgerRuleException;
import com.sametkorkmaz.walletledger.ledger.service.IdempotencyKeyReusedException;
import com.sametkorkmaz.walletledger.ledger.service.IdempotencyRequestInProgressException;
import com.sametkorkmaz.walletledger.ledger.service.PostingService;
import com.sametkorkmaz.walletledger.ledger.service.TransferResult;
import com.sametkorkmaz.walletledger.shared.config.ProblemAuthenticationEntryPoint;
import com.sametkorkmaz.walletledger.shared.config.SecurityConfig;
import com.sametkorkmaz.walletledger.shared.domain.UserId;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.core.io.ClassPathResource;
import org.springframework.dao.CannotAcquireLockException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import org.springframework.transaction.CannotCreateTransactionException;
import org.springframework.web.ErrorResponseException;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;

@WebMvcTest(TransferController.class)
@Import({SecurityConfig.class, ProblemAuthenticationEntryPoint.class})
class TransferControllerTest {

    private static final UUID USER = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID IDEMPOTENCY_KEY = UUID.fromString("55555555-5555-5555-5555-555555555555");
    private static final UUID FROM = UUID.fromString("22222222-2222-2222-2222-222222222222");
    private static final UUID TO = UUID.fromString("33333333-3333-3333-3333-333333333333");
    private static final UUID ENTRY = UUID.fromString("44444444-4444-4444-4444-444444444444");
    @MockitoBean
    JwtDecoder jwtDecoder;
    @Autowired
    private MockMvcTester mvc;
    @MockitoBean
    private PostingService postingService;

    private static String readRequest(String name) throws IOException {
        return new ClassPathResource("requests/" + name).getContentAsString(StandardCharsets.UTF_8);
    }

    private MvcTestResult postTransfer(String userId, String body) {
        return postTransfer(userId, IDEMPOTENCY_KEY.toString(), body);
    }

    private MvcTestResult postTransfer(String userId, String idempotencyKey, String body) {
        return mvc.post().uri("/api/v1/transfers")
                .with(jwt().jwt(j -> j.subject(userId)))
                .header("Idempotency-Key", idempotencyKey)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body)
                .exchange();
    }

    @Nested
    @DisplayName("POST /transfers")
    class PostTransfers {

        @Test
        void returns201WithLocationAndEntryIdWhenRequestIsValid() throws IOException {
            given(postingService.createTransfer(any(), any(), any(), any(), any(), any())).willReturn(new TransferResult(EntryId.of(ENTRY), false));

            MvcTestResult result = postTransfer(USER.toString(), readRequest("create-transfer.json"));

            assertThat(result).hasStatus(HttpStatus.CREATED);
            assertThat(result).headers().hasValue("Location", "http://localhost/api/v1/transfers/" + ENTRY);
            assertThat(result).bodyJson().extractingPath("$.entryId").isEqualTo(ENTRY.toString());
        }

        @Test
        void passesRequestValuesToServiceWhenRequestIsValid() throws IOException {
            given(postingService.createTransfer(any(), any(), any(), any(), any(), any())).willReturn(new TransferResult(EntryId.of(ENTRY), false));

            postTransfer(USER.toString(), readRequest("create-transfer.json"));

            then(postingService).should()
                    .createTransfer(UserId.of(USER), IDEMPOTENCY_KEY, AccountId.of(FROM), AccountId.of(TO), "10.00", "Rent");
        }

        @Test
        void returnsNoReplayedHeaderWhenRequestIsNew() throws IOException {
            given(postingService.createTransfer(any(), any(), any(), any(), any(), any())).willReturn(new TransferResult(EntryId.of(ENTRY), false));

            MvcTestResult result = postTransfer(USER.toString(), readRequest("create-transfer.json"));

            assertThat(result).hasStatus(HttpStatus.CREATED);
            assertThat(result).headers().doesNotContainHeader("Idempotent-Replayed");
            assertThat(result).bodyJson().extractingPath("$.entryId").isEqualTo(ENTRY.toString());
        }

        @Test
        void returnsReplayedTrueWith201WhenSameRequest() throws IOException {
            given(postingService.createTransfer(any(), any(), any(), any(), any(), any())).willReturn(new TransferResult(EntryId.of(ENTRY), true));

            MvcTestResult result = postTransfer(USER.toString(), readRequest("create-transfer.json"));

            assertThat(result).hasStatus(HttpStatus.CREATED);
            assertThat(result).headers().hasValue("Idempotent-Replayed", "true");
            assertThat(result).bodyJson().extractingPath("$.entryId").isEqualTo(ENTRY.toString());
        }

        @Test
        void returns401WhenJwtTokenIsMissing() throws IOException {
            MvcTestResult result = mvc.post().uri("/api/v1/transfers")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(readRequest("create-transfer.json"))
                    .exchange();

            assertThat(result).hasStatus(HttpStatus.UNAUTHORIZED);
            assertThat(result).hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
            assertThat(result).bodyJson().extractingPath("$.errorCode").isEqualTo("REQUEST-401-001");
            then(postingService).shouldHaveNoInteractions();
        }

        @Test
        void returns401WhenJwtTokenIsInvalid() throws IOException {
            given(jwtDecoder.decode(any())).willThrow(new BadJwtException("Invalid jwt"));

            MvcTestResult result = mvc.post().uri("/api/v1/transfers")
                    .contentType(MediaType.APPLICATION_JSON)
                    .header("Authorization", "Bearer abc")
                    .content(readRequest("create-transfer.json"))
                    .exchange();

            assertThat(result).hasStatus(HttpStatus.UNAUTHORIZED);
            assertThat(result).hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
            assertThat(result).bodyJson().extractingPath("$.errorCode").isEqualTo("REQUEST-401-001");
            then(postingService).shouldHaveNoInteractions();
        }

        @Test
        void returns400WhenIdempotentHeaderIsMissing() throws IOException {
            MvcTestResult result = mvc.post().uri("/api/v1/transfers")
                    .with(jwt().jwt(j -> j.subject(USER.toString())))
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(readRequest("create-transfer.json"))
                    .exchange();

            assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
            assertThat(result).hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
            assertThat(result).bodyJson().extractingPath("$.errorCode").isEqualTo("REQUEST-400-001");
        }

        @Test
        void returns400WhenIdempotencyKeyIsNotUUID() throws IOException {
            MvcTestResult result = mvc.post().uri("/api/v1/transfers")
                    .with(jwt().jwt(j -> j.subject(USER.toString())))
                    .header("Idempotency-Key", "abc")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(readRequest("create-transfer.json"))
                    .exchange();

            assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
            assertThat(result).hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
            assertThat(result).bodyJson().extractingPath("$.errorCode").isEqualTo("REQUEST-400-002");
            assertThat(result).bodyJson().extractingPath("$.detail").asString().doesNotContain("java.");
        }

        @Test
        void returns400WhenAmountIsMissing() throws IOException {
            MvcTestResult result = postTransfer(USER.toString(), readRequest("create-transfer-missing-amount.json"));

            assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
            assertThat(result).bodyJson().extractingPath("$.errorCode").isEqualTo("REQUEST-400-004");
            assertThat(result).bodyJson().extractingPath("$.fieldErrors[*].field").asArray().containsExactlyInAnyOrder("amount");

            then(postingService).shouldHaveNoInteractions();
        }

        @Test
        void returns400WhenAmountIsNotADecimalString() throws IOException {
            MvcTestResult result = postTransfer(USER.toString(), readRequest("create-transfer-invalid-amount.json"));

            assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
            assertThat(result).bodyJson().extractingPath("$.errorCode").isEqualTo("REQUEST-400-004");
            assertThat(result).bodyJson().extractingPath("$.fieldErrors[*].field").asArray().containsExactlyInAnyOrder("amount");

            then(postingService).shouldHaveNoInteractions();
        }

        @Test
        void returns400WhenDescriptionIsBlank() throws IOException {
            MvcTestResult result = postTransfer(USER.toString(), readRequest("create-transfer-blank-description.json"));

            assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
            assertThat(result).bodyJson().extractingPath("$.errorCode").isEqualTo("REQUEST-400-004");
            assertThat(result).bodyJson().extractingPath("$.fieldErrors[*].field").asArray().containsExactly("description");

            then(postingService).shouldHaveNoInteractions();
        }

        @Test
        void returns400WhenFromAccountIdIsInvalid() throws IOException {
            MvcTestResult result = postTransfer(USER.toString(), readRequest("create-transfer-invalid-from-account-id.json"));

            assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
            assertThat(result).bodyJson().extractingPath("$.errorCode").isEqualTo("REQUEST-400-003");
            assertThat(result).bodyJson().extractingPath("$.detail").isEqualTo("Field fromAccountId has an invalid value");
            assertThat(result).bodyJson().extractingPath("$.detail").asString().doesNotContain("java.", "tools.jackson", "abc");

            then(postingService).shouldHaveNoInteractions();
        }

        @Test
        void returns400WhenFromAccountIdIsMissing() throws IOException {
            MvcTestResult result = postTransfer(USER.toString(), readRequest("create-transfer-missing-from-account-id.json"));

            assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
            assertThat(result).bodyJson().extractingPath("$.errorCode").isEqualTo("REQUEST-400-004");
            assertThat(result).bodyJson().extractingPath("$.fieldErrors[*].field").asArray().containsExactly("fromAccountId");

            then(postingService).shouldHaveNoInteractions();
        }

        @Test
        void returns400WhenRequestIsInvalidJson() {
            MvcTestResult result = postTransfer(USER.toString(), """
                    }
                    """);

            assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
            assertThat(result).bodyJson().extractingPath("$.errorCode").isEqualTo("REQUEST-400-003");
            assertThat(result).bodyJson().extractingPath("$.detail").isEqualTo("Request body is malformed");

            then(postingService).shouldHaveNoInteractions();
        }


        @Test
        void returns404WhenAccountIsUnknown() throws IOException {
            given(postingService.createTransfer(any(), any(), any(), any(), any(), any()))
                    .willThrow(new AccountNotFoundException(AccountId.of(TO)));

            MvcTestResult result = postTransfer(USER.toString(), readRequest("create-transfer.json"));

            assertThat(result).hasStatus(HttpStatus.NOT_FOUND);
            assertThat(result).hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
            assertThat(result).bodyJson().extractingPath("$.errorCode").isEqualTo("LEDGER-404-001");
        }

        @Test
        void returns409WhenIdempotencyRequestInProgress() throws IOException {
            given(postingService.createTransfer(any(), any(), any(), any(), any(), any()))
                    .willThrow(new IdempotencyRequestInProgressException("Idempotency key is in progress"));

            MvcTestResult result = postTransfer(USER.toString(), readRequest("create-transfer.json"));

            assertThat(result).hasStatus(HttpStatus.CONFLICT);
            assertThat(result).hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
            assertThat(result).bodyJson().extractingPath("$.errorCode").isEqualTo("LEDGER-409-001");
        }

        @Test
        void returns422WhenLedgerRuleIsBroken() throws IOException {
            given(postingService.createTransfer(any(), any(), any(), any(), any(), any()))
                    .willThrow(new LedgerRuleException("Entry does not balance for EUR"));

            MvcTestResult result = postTransfer(USER.toString(), readRequest("create-transfer.json"));

            assertThat(result).hasStatus(HttpStatus.UNPROCESSABLE_CONTENT);
            assertThat(result).hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
            assertThat(result).bodyJson().extractingPath("$.detail").isEqualTo("Entry does not balance for EUR");
            assertThat(result).bodyJson().extractingPath("$.errorCode").isEqualTo("LEDGER-422-000");
        }

        @Test
        void returns422WhenIdempotencyKeyIsReused() throws IOException {
            given(postingService.createTransfer(any(), any(), any(), any(), any(), any()))
                    .willThrow(new IdempotencyKeyReusedException("Idempotency key is reused = " + IDEMPOTENCY_KEY));

            MvcTestResult result = postTransfer(USER.toString(), readRequest("create-transfer.json"));

            assertThat(result).hasStatus(HttpStatus.UNPROCESSABLE_CONTENT);
            assertThat(result).hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
            assertThat(result).bodyJson().extractingPath("$.errorCode").isEqualTo("LEDGER-422-020");
        }

        @Test
        void returns503WhenCanNotAcquireLock() throws IOException {
            given(postingService.createTransfer(any(), any(), any(), any(), any(), any()))
                    .willThrow(new CannotAcquireLockException("Can not acquire lock"));
            MvcTestResult result = postTransfer(USER.toString(), readRequest("create-transfer.json"));

            assertThat(result).hasStatus(HttpStatus.SERVICE_UNAVAILABLE);
            assertThat(result).hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
            assertThat(result).headers().hasValue(HttpHeaders.RETRY_AFTER, "1");
            assertThat(result).bodyJson().extractingPath("$.errorCode").isEqualTo("LEDGER-503-001");
        }

        @Test
        void returns503WhenCanNotCreateTransaction() throws IOException {
            given(postingService.createTransfer(any(), any(), any(), any(), any(), any()))
                    .willThrow(new CannotCreateTransactionException("Can not create transaction"));
            MvcTestResult result = postTransfer(USER.toString(), readRequest("create-transfer.json"));

            assertThat(result).hasStatus(HttpStatus.SERVICE_UNAVAILABLE);
            assertThat(result).hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
            assertThat(result).headers().hasValue(HttpHeaders.RETRY_AFTER, "1");
            assertThat(result).bodyJson().extractingPath("$.errorCode").isEqualTo("LEDGER-503-001");
        }

        @Test
        void returns500WhenServiceThrowsUnexpectedError() throws IOException {
            given(postingService.createTransfer(any(), any(), any(), any(), any(), any()))
                    .willThrow(new RuntimeException("db password=secret"));

            MvcTestResult result = postTransfer(USER.toString(), readRequest("create-transfer.json"));

            assertThat(result).hasStatus(HttpStatus.INTERNAL_SERVER_ERROR);
            assertThat(result).hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
            assertThat(result).bodyJson().extractingPath("$.errorCode").isEqualTo("INTERNAL-500-000");
            assertThat(result).bodyJson().extractingPath("$.detail").isEqualTo("Unexpected error");
            assertThat(result).bodyJson().asString().doesNotContain("secret", "RuntimeException", "java.");
        }

        @Test
        void returns500WhenSpringErrorIsServerSide() throws IOException {
            given(postingService.createTransfer(any(), any(), any(), any(), any(), any()))
                    .willThrow(new ErrorResponseException(HttpStatus.SERVICE_UNAVAILABLE));

            MvcTestResult result = postTransfer(USER.toString(), readRequest("create-transfer.json"));

            assertThat(result).hasStatus(HttpStatus.INTERNAL_SERVER_ERROR);
            assertThat(result).hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
            assertThat(result).bodyJson().extractingPath("$.errorCode").isEqualTo("INTERNAL-500-000");
            assertThat(result).bodyJson().extractingPath("$.detail").isEqualTo("Unexpected error");
        }

        @Test
        void returns405WithAllowHeaderWhenMethodIsNotSupported() {
            MvcTestResult result = mvc.get().uri("/api/v1/transfers")
                    .with(jwt().jwt(j -> j.subject(USER.toString())))
                    .exchange();

            assertThat(result).hasStatus(HttpStatus.METHOD_NOT_ALLOWED);
            assertThat(result).bodyJson().extractingPath("$.errorCode").isEqualTo("REQUEST-405-000");
            assertThat(result).headers().containsHeader("Allow").asString().contains("POST");
        }
    }
}
