package com.sametkorkmaz.walletledger.shared.api;

import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import org.springframework.http.MediaType;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@ApiResponse(responseCode = "400",
        description = """
                The request body is not valid:

                - `REQUEST-400-003`: malformed body
                - `REQUEST-400-004`: missing or invalid fields, listed in `fieldErrors`""",
        content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                schema = @Schema(implementation = ApiProblem.class)))
@ApiResponse(responseCode = "500",
        description = "Unexpected server error (`INTERNAL-500-000`)",
        content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                schema = @Schema(implementation = ApiProblem.class)))
public @interface CommonErrorResponses {
}
