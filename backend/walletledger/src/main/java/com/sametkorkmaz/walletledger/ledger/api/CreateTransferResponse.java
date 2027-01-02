package com.sametkorkmaz.walletledger.ledger.api;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.UUID;

public record CreateTransferResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Id of the ledger entry that recorded the transfer")
        UUID entryId) {

}
