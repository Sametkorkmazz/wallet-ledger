package com.sametkorkmaz.walletledger.users.api;

import com.jayway.jsonpath.JsonPath;
import com.sametkorkmaz.walletledger.TestcontainersConfiguration;
import com.sametkorkmaz.walletledger.ledger.persistence.TestData;
import com.sametkorkmaz.walletledger.users.config.JwtProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class LoginIntegrationTest {

    @Autowired
    JdbcTemplate jdbcTemplate;
    @Autowired
    JwtProperties jwtProperties;
    @Autowired
    MockMvcTester mvc;

    private static String read(MvcTestResult result, String path) throws Exception {
        return JsonPath.read(result.getResponse().getContentAsString(), path);
    }

    private MvcTestResult post(String url, String body) {
        return mvc.post().uri(url)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body)
                .exchange();
    }

    @BeforeEach
    public void cleanTables() {
        TestData.cleanTables(jdbcTemplate);
    }

    @Test
    void signedUpUserCanLogIn() throws Exception {
        MvcTestResult signUp = signUp();
        assertThat(signUp).hasStatus(HttpStatus.CREATED);

        String userId = read(signUp, "$.userId");
        MvcTestResult login = login();
        assertThat(login).hasStatus(HttpStatus.OK);

        String token = read(login, "$.accessToken");
        byte[] keyBytes = Base64.getDecoder().decode(jwtProperties.secret());
        SecretKey secretKey = new SecretKeySpec(keyBytes, "HmacSHA256");
        NimbusJwtDecoder nimbusJwtDecoder = NimbusJwtDecoder.withSecretKey(secretKey).macAlgorithm(MacAlgorithm.HS256).build();
        Jwt jwt = nimbusJwtDecoder.decode(token);
        assertThat(jwt.getSubject()).isEqualTo(userId);
    }

    @Test
    void loginTokenIsAcceptedByTransfers() throws Exception {
        MvcTestResult signUp = signUp();
        assertThat(signUp).hasStatus(HttpStatus.CREATED);

        MvcTestResult login = login();
        assertThat(login).hasStatus(HttpStatus.OK);

        String token = read(login, "$.accessToken");
        MvcTestResult transfers = mvc.post().uri("/api/v1/transfers")
                .contentType(MediaType.APPLICATION_JSON)
                .header("Idempotency-key", "ae3944d5-9bbf-4c14-8b50-f057eaac07dc")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .content("""
                        {
                            "fromAccountId": "ae3944d5-9bbf-4c14-8b50-f057eaac07dc",
                            "toAccountId": "4ef2f0d5-e74e-4db3-9f85-0837ad242f7e",
                            "amount": "10.00",
                            "description": "test"
                        }
                        """)
                .exchange();
        assertThat(transfers).hasStatus(HttpStatus.NOT_FOUND);
    }

    private MvcTestResult login() {
        return post("/api/v1/auth/login", """
                {
                "email": "ann@x.com",
                "password": "test123456"
                }
                """);
    }

    private MvcTestResult signUp() {
        return post("/api/v1/users", """
                {
                "email": "Ann@X.com",
                "password": "test123456"
                }
                """);
    }
}
