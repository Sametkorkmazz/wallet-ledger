package com.sametkorkmaz.walletledger.shared.config;

import com.sametkorkmaz.walletledger.TestcontainersConfiguration;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = {"springdoc.api-docs.enabled=true", "springdoc.swagger-ui.enabled=true"})
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class OpenApiEnabledTest {

    @Autowired
    MockMvcTester mvc;

    @Test
    void returns200ForApiDocs() {
        MvcTestResult result = mvc.get().uri("/v3/api-docs").exchange();

        assertThat(result).hasStatus(HttpStatus.OK);
    }

    @Test
    void definesBearerAuthAndAppliesItGlobally() {
        MvcTestResult result = mvc.get().uri("/v3/api-docs").exchange();

        assertThat(result).hasStatus(HttpStatus.OK);
        assertThat(result).bodyJson().extractingPath("$.components.securitySchemes.bearerAuth.scheme").isEqualTo("bearer");
        assertThat(result).bodyJson().hasPath("$.security[0].bearerAuth");
    }

    @Test
    void loginAndSignUpNeedNoToken() {
        MvcTestResult result = mvc.get().uri("/v3/api-docs").exchange();

        assertThat(result).hasStatus(HttpStatus.OK);
        assertThat(result).bodyJson().extractingPath("$.paths['/api/v1/auth/login'].post.security").isEmpty();
        assertThat(result).bodyJson().extractingPath("$.paths['/api/v1/users'].post.security").isEmpty();
    }

    @Test
    void transfersInheritGlobalSecurity() {
        MvcTestResult result = mvc.get().uri("/v3/api-docs").exchange();

        assertThat(result).hasStatus(HttpStatus.OK);
        assertThat(result).bodyJson().doesNotHavePath("$.paths['/api/v1/transfers'].post.security");
    }

    @Test
    void everyEndpointHasASummary() {
        MvcTestResult result = mvc.get().uri("/v3/api-docs").exchange();

        assertThat(result).bodyJson().extractingPath("$.paths.*.*").asArray()
                .isNotEmpty()
                .allSatisfy(operation -> assertThat(operation)
                        .asInstanceOf(InstanceOfAssertFactories.MAP)
                        .containsKey("summary"));
    }
}
