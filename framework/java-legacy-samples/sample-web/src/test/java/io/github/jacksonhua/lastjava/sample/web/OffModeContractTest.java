package io.github.jacksonhua.lastjava.sample.web;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    properties = "java-legacy.web.response.mode=OFF"
)
class OffModeContractTest {

    @Autowired
    private TestRestTemplate restTemplate;

    @Test
    void leavesOrdinaryControllerResponseUntouched() {
        ResponseEntity<Map> response = restTemplate.getForEntity("/api/mode/ok", Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().get("value")).isEqualTo("ok");
        assertThat(response.getBody()).doesNotContainKey("success");
        assertThat(response.getHeaders().getFirst("X-Request-Id")).isNull();
    }
}
