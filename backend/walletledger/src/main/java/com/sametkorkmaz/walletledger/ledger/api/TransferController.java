package com.sametkorkmaz.walletledger.ledger.api;

import com.sametkorkmaz.walletledger.ledger.domain.AccountId;
import com.sametkorkmaz.walletledger.ledger.service.PostingService;
import com.sametkorkmaz.walletledger.ledger.service.TransferResult;
import com.sametkorkmaz.walletledger.shared.domain.UserId;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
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
public class TransferController {
    private static final String REPLAYED_HEADER = "Idempotent-Replayed";

    private final PostingService postingService;

    @PostMapping
    public ResponseEntity<CreateTransferResponse> create(@RequestHeader(name = "Idempotency-Key") UUID idempotencyKey,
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
