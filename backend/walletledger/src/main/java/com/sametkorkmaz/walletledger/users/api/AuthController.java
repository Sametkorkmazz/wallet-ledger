package com.sametkorkmaz.walletledger.users.api;

import com.sametkorkmaz.walletledger.shared.api.ApiProblem;
import com.sametkorkmaz.walletledger.shared.api.CommonErrorResponses;
import com.sametkorkmaz.walletledger.users.domain.EmailAddress;
import com.sametkorkmaz.walletledger.users.service.LoginService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
@Tag(name = "Auth", description = "User login")
@CommonErrorResponses
public class AuthController {
    private final LoginService loginService;

    @PostMapping(value = "/login")
    @SecurityRequirements
    @Operation(summary = "Log in",
            description = """
                    Checks the email and password and returns a JWT access token. No access token is needed.
                    Send the token with other requests: `Authorization: Bearer {token}`.""")
    @ApiResponse(responseCode = "200", description = "Logged in. The access token is valid for 15 minutes")
    @ApiResponse(responseCode = "401",
            description = """
                    Email or password is wrong (`USERS-401-001`).
                    The response does not say which one, so it does not reveal which emails are registered.""",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ApiProblem.class)))
    @ApiResponse(responseCode = "422",
            description = "Email format is invalid (`USERS-422-001`)",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ApiProblem.class)))
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest loginRequest) {
        String jwt = loginService.login(new EmailAddress(loginRequest.email()), loginRequest.password());
        return ResponseEntity.ok(new LoginResponse(jwt));
    }
}
