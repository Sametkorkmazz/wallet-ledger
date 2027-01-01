package com.sametkorkmaz.walletledger.ledger.domain;

import com.sametkorkmaz.walletledger.shared.domain.NotFoundException;

public class AccountNotFoundException extends NotFoundException {
    public AccountNotFoundException() {
        super("LEDGER-404-001", "Account not found");
    }
}
