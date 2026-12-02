package com.sametkorkmaz.walletledger.ledger.service;

import com.sametkorkmaz.walletledger.ledger.domain.ErrorCode;

public class IdempotencyRequestInProgressException extends ConflictException {
    public IdempotencyRequestInProgressException(String message) {
        super(message, ErrorCode.IDEMPOTENCY_REQUEST_IN_PROGRESS);
    }
}
