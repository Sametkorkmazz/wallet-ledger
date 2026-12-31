package com.sametkorkmaz.walletledger.users.service;

import com.sametkorkmaz.walletledger.users.domain.EmailAddress;
import com.sametkorkmaz.walletledger.users.domain.InvalidCredentialsException;
import com.sametkorkmaz.walletledger.users.domain.User;
import com.sametkorkmaz.walletledger.users.persistence.UserStore;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class LoginService {
    private final UserStore userStore;
    private final PasswordEncoder passwordEncoder;
    private final TokenIssuer tokenIssuer;
    private final String dummyHash;

    public LoginService(UserStore userStore, PasswordEncoder passwordEncoder, TokenIssuer tokenIssuer) {
        this.userStore = userStore;
        this.passwordEncoder = passwordEncoder;
        this.tokenIssuer = tokenIssuer;
        this.dummyHash = passwordEncoder.encode("test");
    }

    public String login(EmailAddress emailAddress, String rawPassword) {
        User user = userStore.findByEmail(emailAddress).orElseThrow(() -> {
            passwordEncoder.matches("dummy", dummyHash);
            return new InvalidCredentialsException();
        });
        if (!passwordEncoder.matches(rawPassword, user.passwordHash())) {
            throw new InvalidCredentialsException();
        }
        return tokenIssuer.issue(user.id());
    }
}
