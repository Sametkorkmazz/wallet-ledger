package com.sametkorkmaz.walletledger.users.persistence;

import com.sametkorkmaz.walletledger.users.domain.EmailAddress;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import org.hibernate.annotations.Generated;
import org.hibernate.generator.EventType;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Getter
@Entity
@Table(name = "users")
class UserEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(unique = true, nullable = false, length = 255)
    private String email;

    @Column(nullable = false, length = 255)
    private String passwordHash;

    @Generated(event = EventType.INSERT)
    @Column(name = "created_at", updatable = false, insertable = false, nullable = false)
    private Instant createdAt;

    protected UserEntity() {
    }

    public UserEntity(EmailAddress email, String passwordHash) {
        Objects.requireNonNull(email, "email must not be null");
        Objects.requireNonNull(passwordHash, "passwordHash must not be null");
        this.email = email.email();
        this.passwordHash = passwordHash;
    }
}
