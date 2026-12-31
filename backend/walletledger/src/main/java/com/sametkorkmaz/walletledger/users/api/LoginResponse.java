package com.sametkorkmaz.walletledger.users.api;

public record LoginResponse(String accessToken) {
    @Override
    public String toString() {
        return "LoginResponse{}";
    }
}
