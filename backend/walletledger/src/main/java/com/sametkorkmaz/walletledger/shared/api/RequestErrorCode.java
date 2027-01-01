package com.sametkorkmaz.walletledger.shared.api;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
@Getter
public enum RequestErrorCode {
    MISSING_HEADER("REQUEST-400-001", "Missing request header"),
    INVALID_PARAMETER("REQUEST-400-002", "Invalid request parameter"),
    MALFORMED_BODY("REQUEST-400-003", "Malformed request body"),
    INVALID_BODY("REQUEST-400-004", "Invalid request body"),
    UNAUTHENTICATED("REQUEST-401-001", "Authentication required");

    private final String code;
    private final String title;
}
