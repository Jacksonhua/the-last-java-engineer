package io.github.jacksonhua.lastjava.sample.web;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class StandardModeContractTest {

    @Autowired
    private TestRestTemplate restTemplate;

    @Test
    void preservesApiExceptionStatusAndUsesEnvelope() {
        ResponseEntity<Map> response = restTemplate.getForEntity("/api/mode/error", Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().get("success")).isEqualTo(false);
        assertThat(response.getBody().get("code")).isEqualTo(40901);
        assertThat(response.getBody().get("message")).isEqualTo("mode conflict");

        String headerTraceId = response.getHeaders().getFirst("X-Request-Id");
        assertThat(headerTraceId).isNotBlank();
        assertThat(response.getBody().get("traceId")).isEqualTo(headerTraceId);
    }
}
