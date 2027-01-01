package com.sametkorkmaz.walletledger.ledger.api;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record CreateTransferRequest(
        @NotNull(message = "fromAccountId must not be null")
        @Schema(description = "Account the money leaves. Must belong to the signed-in user")
        UUID fromAccountId,

        @NotNull(message = "toAccountId must not be null")
        @Schema(description = "Account the money goes to. Must have the same currency")
        UUID toAccountId,

        @NotBlank(message = "description must not be empty")
        @Size(max = 255, message = "description must be at max 255 characters")
        @Schema(description = "Text stored with the transfer", example = "Rent for January")
        String description,

        @Pattern(regexp = "-?\\d+(\\.\\d+)?", message = "amount must be a decimal number")
        @NotBlank(message = "amount must not be blank")
        @Schema(description = "Positive amount as a decimal string, in the currency of the accounts",
                example = "108.37")
        String amount
) {
}
