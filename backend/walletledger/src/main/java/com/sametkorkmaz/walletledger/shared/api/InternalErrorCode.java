package com.sametkorkmaz.walletledger.shared.api;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
@Getter
public enum InternalErrorCode {
    INTERNAL_SERVER_ERROR("INTERNAL-500-000", "Internal server error");

    private final String code;
    private final String title;
}
