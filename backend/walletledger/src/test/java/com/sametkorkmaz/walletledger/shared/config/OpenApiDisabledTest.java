package com.sametkorkmaz.walletledger.shared.config;

import com.sametkorkmaz.walletledger.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class OpenApiDisabledTest {

    @Autowired
    MockMvcTester mvc;

    @Test
    void returns404ForApiDocs() {
        MvcTestResult result = mvc.get().uri("/v3/api-docs")
                .exchange();

        assertThat(result).hasStatus(HttpStatus.NOT_FOUND);
    }

    @Test
    void returns404ForSwaggerUi() {
        MvcTestResult result = mvc.get().uri("/swagger-ui.html")
                .exchange();

        assertThat(result).hasStatus(HttpStatus.NOT_FOUND);
    }
}
