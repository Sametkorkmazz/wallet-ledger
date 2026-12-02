package com.sametkorkmaz.walletledger.ledger.service;

import com.sametkorkmaz.walletledger.ledger.domain.ErrorCode;
import com.sametkorkmaz.walletledger.ledger.domain.LedgerRuleException;

public class InsufficientFundsException extends LedgerRuleException {
    public InsufficientFundsException(String message) {
        super(ErrorCode.INSUFFICIENT_FUNDS, message);
    }
}
