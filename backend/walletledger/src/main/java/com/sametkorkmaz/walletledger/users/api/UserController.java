package com.sametkorkmaz.walletledger.users.api;

import com.sametkorkmaz.walletledger.shared.domain.UserId;
import com.sametkorkmaz.walletledger.users.domain.EmailAddress;
import com.sametkorkmaz.walletledger.users.domain.Password;
import com.sametkorkmaz.walletledger.users.service.SignUpService;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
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
public class UserController {
    private final SignUpService signUpService;

    @SecurityRequirements
    @PostMapping
    public ResponseEntity<SignUpResponse> signUp(@Valid @RequestBody SignUpRequest request) {
        UserId userId = signUpService.signUp(new EmailAddress(request.email()), new Password(request.password()));

        URI location = ServletUriComponentsBuilder.fromCurrentRequestUri()
                .path("/{id}")
                .build(userId.toString());
        return ResponseEntity.created(location).body(new SignUpResponse(userId.value()));
    }
}
