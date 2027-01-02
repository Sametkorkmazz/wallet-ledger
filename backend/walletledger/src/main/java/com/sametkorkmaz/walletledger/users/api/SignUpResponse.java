package com.sametkorkmaz.walletledger.users.api;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.UUID;

public record SignUpResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Created user id")
        UUID userId) {
}
