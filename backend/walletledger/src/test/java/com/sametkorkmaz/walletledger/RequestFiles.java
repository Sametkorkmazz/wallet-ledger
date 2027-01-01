package com.sametkorkmaz.walletledger;

import org.springframework.core.io.ClassPathResource;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

public final class RequestFiles {
    private RequestFiles() {

    }

    public static String readRequest(String name) throws IOException {
        return new ClassPathResource("requests/" + name).getContentAsString(StandardCharsets.UTF_8);
    }
}
