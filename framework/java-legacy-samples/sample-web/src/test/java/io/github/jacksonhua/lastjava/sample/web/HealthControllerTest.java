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
class HealthControllerTest {

    @Autowired
    private TestRestTemplate restTemplate;

    @Test
    void healthEndpointUsesStandardEnvelopeAndSharedTraceId() {
        ResponseEntity<Map> response = restTemplate.getForEntity("/api/health", Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();

        assertThat(response.getBody().get("success")).isEqualTo(true);
        assertThat(response.getBody().get("code")).isEqualTo(0);
        assertThat(response.getBody().get("message")).isEqualTo("请求成功");

        Object data = response.getBody().get("data");
        assertThat(data).isInstanceOf(Map.class);
        assertThat(((Map<?, ?>) data).get("status")).isEqualTo("UP");
        assertThat(((Map<?, ?>) data).get("service")).isEqualTo("java-legacy-sample-web");

        String headerTraceId = response.getHeaders().getFirst("X-Request-Id");
        assertThat(headerTraceId).isNotBlank();
        assertThat(response.getBody().get("traceId")).isEqualTo(headerTraceId);
    }
}
