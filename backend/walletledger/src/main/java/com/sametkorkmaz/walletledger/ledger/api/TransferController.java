package com.sametkorkmaz.walletledger.ledger.api;

import com.sametkorkmaz.walletledger.ledger.domain.AccountId;
import com.sametkorkmaz.walletledger.ledger.service.PostingService;
import com.sametkorkmaz.walletledger.ledger.service.TransferResult;
import com.sametkorkmaz.walletledger.shared.api.ApiProblem;
import com.sametkorkmaz.walletledger.shared.api.CommonErrorResponses;
import com.sametkorkmaz.walletledger.shared.domain.UserId;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.Objects;
import java.util.UUID;

@RestController
@RequestMapping(value = "/api/v1/transfers")
@RequiredArgsConstructor
@Tag(name = "Transfers", description = "Money transfers between accounts")
@CommonErrorResponses
public class TransferController {
    private static final String REPLAYED_HEADER = "Idempotent-Replayed";

    private final PostingService postingService;

    @PostMapping
    @Operation(summary = "Transfer money between two accounts",
            description = """
                    Moves money from an account of the signed-in user to another account in the same currency.

                    Safe to retry: the same `Idempotency-Key` with the same body returns the first result
                    and moves the money only once.""",
            operationId = "createTransfer")
    @ApiResponse(responseCode = "201",
            description = "Transfer completed, or an earlier result returned again for the same `Idempotency-Key`",
            headers = {
                    @Header(name = "Location", description = "URL of the ledger entry",
                            schema = @Schema(type = "string", format = "uri")),
                    @Header(name = REPLAYED_HEADER,
                            description = "`true` when an earlier result is returned. Absent otherwise",
                            schema = @Schema(type = "boolean"))})
    @ApiResponse(responseCode = "401",
            description = "Access token is missing, invalid or expired (`REQUEST-401-001`)",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ApiProblem.class)))
    @ApiResponse(responseCode = "404",
            description = """
                    An account does not exist or the source account belongs to another user (`LEDGER-404-001`).
                    Both cases get the same response.""",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ApiProblem.class)))
    @ApiResponse(responseCode = "409",
            description = """
                    A request with the same `Idempotency-Key` is still being processed (`LEDGER-409-001`).
                    Retry later with the same key.""",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ApiProblem.class)))
    @ApiResponse(responseCode = "422",
            description = """
                    A business rule is broken:

                    - `LEDGER-422-011`: currency mismatch
                    - `LEDGER-422-012`: amount is not positive
                    - `LEDGER-422-020`: `Idempotency-Key` was already used with a different request
                    - `LEDGER-422-030`: insufficient funds
                    - `LEDGER-422-000`: another rule, such as the same account on both sides or too many decimals""",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ApiProblem.class)))
    @ApiResponse(responseCode = "503",
            description = "Service is busy (`LEDGER-503-001`). Retry with the same `Idempotency-Key`",
            headers = @Header(name = "Retry-After", description = "Seconds to wait before retrying",
                    schema = @Schema(type = "integer")),
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ApiProblem.class)))
    public ResponseEntity<CreateTransferResponse> create(
            @Parameter(description = """
                    Unique key for this transfer. Reuse it when you retry.

                    - `REQUEST-400-001`: header is missing
                    - `REQUEST-400-002`: value is not a UUID""")
            @RequestHeader(name = "Idempotency-Key") UUID idempotencyKey,
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody CreateTransferRequest request) {
        String subject = Objects.requireNonNull(jwt.getSubject(), "token must have a subject");
        UUID userId = UUID.fromString(subject);
        TransferResult result = postingService.createTransfer(UserId.of(userId), idempotencyKey, AccountId.of(request.fromAccountId()), AccountId.of(request.toAccountId()),
                request.amount(), request.description());

        URI uri = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .build(result.entryId().value());
        CreateTransferResponse body = new CreateTransferResponse(result.entryId().value());
        ResponseEntity.BodyBuilder response = ResponseEntity.created(uri);
        if (result.replayed()) {
            response.header(REPLAYED_HEADER, "true");
        }
        return response.body(body);
    }
}
