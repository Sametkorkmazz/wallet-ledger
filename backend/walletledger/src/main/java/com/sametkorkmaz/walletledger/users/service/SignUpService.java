package com.sametkorkmaz.walletledger.users.service;

import com.sametkorkmaz.walletledger.shared.domain.UserId;
import com.sametkorkmaz.walletledger.users.domain.EmailAddress;
import com.sametkorkmaz.walletledger.users.domain.Password;
import com.sametkorkmaz.walletledger.users.persistence.UserStore;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class SignUpService {

    private final PasswordEncoder passwordEncoder;
    private final UserStore userStore;

    public UserId signUp(EmailAddress emailAddress, Password password) {
        String passwordHash = passwordEncoder.encode(password.value());
        return userStore.save(emailAddress, passwordHash);
    }
}
