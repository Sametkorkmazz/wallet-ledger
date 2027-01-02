package com.sametkorkmaz.walletledger.shared.api;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

/**
 * Describes the error body in the OpenAPI spec only. GlobalExceptionHandler builds the real response.
 */
@Schema(description = "Error response (RFC 9457 Problem Details)")
public record ApiProblem(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Short summary of the problem")
        String title,

        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "HTTP status code, same as the response status")
        int status,

        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "What went wrong in this request. The text may change, so do not parse it")
        String detail,

        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Stable error code, safe to map in clients. Format: AREA-STATUS-NUMBER")
        String errorCode,

        @Schema(description = "Invalid fields. Only present for REQUEST-400-004")
        List<FieldError> fieldErrors
) {
    @Schema(description = "One invalid field in the request body")
    public record FieldError(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Name of the field", example = "email")
            String field,

            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Why the value was rejected", example = "email must not be blank")
            String message
    ) {
    }
}
