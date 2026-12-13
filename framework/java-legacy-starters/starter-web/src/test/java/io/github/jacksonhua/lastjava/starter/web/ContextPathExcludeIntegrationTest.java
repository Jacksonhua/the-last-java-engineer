package io.github.jacksonhua.lastjava.starter.web;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.github.jacksonhua.lastjava.starter.web.support.TestApplication;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(
    classes = TestApplication.class,
    properties = {
        "server.servlet.context-path=/app",
        "java-legacy.web.response.exclude-paths=/test/excluded/**"
    }
)
@AutoConfigureMockMvc
class ContextPathExcludeIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void excludePathIsMatchedRelativeToContextPath() throws Exception {
        mockMvc.perform(get("/app/test/excluded").contextPath("/app"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.value").value("excluded"))
            .andExpect(jsonPath("$.success").doesNotExist());
    }
}
