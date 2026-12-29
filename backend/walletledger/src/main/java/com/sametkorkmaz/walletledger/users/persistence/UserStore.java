package com.sametkorkmaz.walletledger.users.persistence;

import com.sametkorkmaz.walletledger.shared.domain.UserId;
import com.sametkorkmaz.walletledger.users.domain.EmailAddress;
import com.sametkorkmaz.walletledger.users.domain.EmailAlreadyRegisteredException;
import com.sametkorkmaz.walletledger.users.domain.User;
import lombok.RequiredArgsConstructor;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;

import java.util.Optional;

@RequiredArgsConstructor
@Component
public class UserStore {
    private final UserRepository userRepository;

    public UserId save(EmailAddress emailAddress, String passwordHash) {
        UserEntity saved = new UserEntity(emailAddress, passwordHash);
        try {
            saved = userRepository.saveAndFlush(saved);
        } catch (DataIntegrityViolationException e) {
            if (e.getCause() instanceof ConstraintViolationException c) {
                switch (c.getConstraintName()) {
                    case "users_email_key", "uq_users_email_lower" -> throw new EmailAlreadyRegisteredException();
                    case null, default -> throw e;
                }
            }
            throw e;
        }
        return UserId.of(saved.getId());
    }

    public Optional<User> findByEmail(EmailAddress emailAddress) {
        return userRepository.findByEmail(emailAddress.email())
                .map(user -> new User(UserId.of(user.getId()), new EmailAddress(user.getEmail()), user.getPasswordHash()));
    }

}
