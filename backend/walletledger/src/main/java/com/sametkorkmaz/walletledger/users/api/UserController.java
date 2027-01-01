package com.sametkorkmaz.walletledger.users.api;

import com.sametkorkmaz.walletledger.shared.api.ApiProblem;
import com.sametkorkmaz.walletledger.shared.api.CommonErrorResponses;
import com.sametkorkmaz.walletledger.shared.domain.UserId;
import com.sametkorkmaz.walletledger.users.domain.EmailAddress;
import com.sametkorkmaz.walletledger.users.domain.Password;
import com.sametkorkmaz.walletledger.users.service.SignUpService;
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
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
@Tag(name = "Users", description = "User registration")
@CommonErrorResponses
public class UserController {
    private final SignUpService signUpService;

    @PostMapping
    @SecurityRequirements
    @Operation(summary = "Sign up a new user",
            description = """
                    Creates a user with an email and password. No access token is needed.
                    The email is trimmed and stored in lower case.
                    Log in afterwards to get an access token.""")
    @ApiResponse(responseCode = "201",
            description = "User created. The `Location` header points to the user")
    @ApiResponse(responseCode = "409",
            description = "Email is already registered, ignoring upper and lower case (`USERS-409-001`)",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ApiProblem.class)))
    @ApiResponse(responseCode = "422",
            description = """
                    Email or password breaks a rule:

                    - `USERS-422-001`: email format is invalid
                    - `USERS-422-002`: password has fewer than 10 characters or more than 72 UTF-8 bytes""",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ApiProblem.class)))
    public ResponseEntity<SignUpResponse> signUp(@Valid @RequestBody SignUpRequest request) {
        UserId userId = signUpService.signUp(new EmailAddress(request.email()), new Password(request.password()));

        URI location = ServletUriComponentsBuilder.fromCurrentRequestUri()
                .path("/{id}")
                .build(userId.toString());
        return ResponseEntity.created(location).body(new SignUpResponse(userId.value()));
    }
}
