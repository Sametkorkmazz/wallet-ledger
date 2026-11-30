package com.sametkorkmaz.walletledger.ledger.service;

import com.sametkorkmaz.walletledger.ledger.domain.ErrorCode;
import com.sametkorkmaz.walletledger.ledger.domain.LedgerRuleException;

public class IdempotencyKeyReusedException extends LedgerRuleException {
    public IdempotencyKeyReusedException(String message) {
        super(ErrorCode.IDEMPOTENCY_KEY_REUSED, message);
    }
}
