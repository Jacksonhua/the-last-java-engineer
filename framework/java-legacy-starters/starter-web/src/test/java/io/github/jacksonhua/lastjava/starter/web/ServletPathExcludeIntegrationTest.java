package io.github.jacksonhua.lastjava.starter.web;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.jacksonhua.lastjava.starter.web.support.TestApplication;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

@SpringBootTest(
    classes = TestApplication.class,
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    properties = {
        "server.servlet.context-path=/app",
        "spring.mvc.servlet.path=/api",
        "java-legacy.web.response.exclude-paths=/test/excluded/**"
    }
)
class ServletPathExcludeIntegrationTest {

    @Autowired
    private TestRestTemplate restTemplate;

    @Test
    void excludePathIsMatchedRelativeToContextAndServletPaths() {
        ResponseEntity<String> response =
            restTemplate.getForEntity("/api/test/excluded", String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody())
            .contains("\"value\":\"excluded\"")
            .doesNotContain("success");
    }
}
