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

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = {"springdoc.api-docs.enabled=true", "springdoc.swagger-ui.enabled=true"})
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class OpenApiContractTest {
    private static final Path SPEC = Path.of("../../docs/api/openapi.yaml");
    @Autowired
    MockMvcTester mvc;

    @Test
    void committedSpecMatchesTheCode() throws IOException {
        MvcTestResult result = mvc.get().uri("/v3/api-docs.yaml").exchange();

        assertThat(result).hasStatus(HttpStatus.OK);
        String generated = result.getResponse().getContentAsString(StandardCharsets.UTF_8);
        if (Boolean.getBoolean("openapi.update")) {
            Files.createDirectories(SPEC.getParent());
            Files.writeString(SPEC, generated);
        }
        assertThat(SPEC)
                .as("API changed. Run ./mvnw test -Dtest=OpenApiContractTest -Dopenapi.update=true and commit the file")
                .content(StandardCharsets.UTF_8)
                .isEqualTo(generated);
    }
}
