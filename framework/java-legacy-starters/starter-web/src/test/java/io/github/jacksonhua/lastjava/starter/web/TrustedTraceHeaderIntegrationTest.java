package io.github.jacksonhua.lastjava.starter.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.github.jacksonhua.lastjava.starter.web.support.TestApplication;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest(
    classes = TestApplication.class,
    properties = {
        "java-legacy.web.trace.trust-incoming-header=true",
        "java-legacy.web.trace.header-name=X-Correlation-Id"
    }
)
@AutoConfigureMockMvc
class TrustedTraceHeaderIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void reusesTrustedValidatedHeader() throws Exception {
        MvcResult result = mockMvc.perform(
                get("/test/ok").header("X-Correlation-Id", "client-trace-1")
            )
            .andExpect(status().isOk())
            .andReturn();

        assertThat(result.getResponse().getHeader("X-Correlation-Id"))
            .isEqualTo("client-trace-1");
    }

    @Test
    void rejectsInvalidTrustedHeaderValue() throws Exception {
        MvcResult result = mockMvc.perform(
                get("/test/ok").header("X-Correlation-Id", "bad trace with spaces")
            )
            .andExpect(status().isOk())
            .andReturn();

        assertThat(result.getResponse().getHeader("X-Correlation-Id"))
            .isNotEqualTo("bad trace with spaces");
    }
}
