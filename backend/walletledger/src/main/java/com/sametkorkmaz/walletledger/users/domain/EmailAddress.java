package com.sametkorkmaz.walletledger.users.domain;

import java.util.Locale;
import java.util.Objects;
import java.util.regex.Pattern;

public record EmailAddress(String email) {
    private static final Pattern PATTERN = Pattern.compile("[^\\s@]+@[^\\s@]+\\.[^\\s@]+");

    public EmailAddress {
        Objects.requireNonNull(email, "email must not be null");
        String trimmed = email.trim().toLowerCase(Locale.ROOT);
        if (trimmed.length() > 255 || !PATTERN.matcher(trimmed).matches()) {
            throw new InvalidEmailException();
        }
        email = trimmed;
    }
}
