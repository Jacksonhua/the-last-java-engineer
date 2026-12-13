package io.github.jacksonhua.lastjava.starter.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import io.github.jacksonhua.lastjava.starter.web.support.TestApplication;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest(classes = TestApplication.class)
@AutoConfigureMockMvc
class StandardModeIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void wrapsOrdinaryJsonAndSharesTraceId() throws Exception {
        MvcResult result = mockMvc.perform(get("/test/ok"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.success").value(true))
            .andExpect(jsonPath("$.code").value(0))
            .andExpect(jsonPath("$.message").value("\u8BF7\u6C42\u6210\u529F"))
            .andExpect(jsonPath("$.data.value").value("ok"))
            .andReturn();

        String headerTraceId = result.getResponse().getHeader("X-Request-Id");
        String bodyTraceId = JsonPath.read(result.getResponse().getContentAsString(), "$.traceId");
        assertThat(headerTraceId).isNotBlank().isEqualTo(bodyTraceId);
        assertThat(MDC.get("traceId")).isNull();
    }

    @Test
    void doesNotTrustClientTraceHeaderByDefault() throws Exception {
        MvcResult result = mockMvc.perform(
                get("/test/ok").header("X-Request-Id", "client-forged")
            )
            .andExpect(status().isOk())
            .andReturn();

        assertThat(result.getResponse().getHeader("X-Request-Id"))
            .isNotEqualTo("client-forged");
    }

    @Test
    void passesThroughSkipApiResponse() throws Exception {
        mockMvc.perform(get("/test/raw"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.value").value("raw"))
            .andExpect(jsonPath("$.success").doesNotExist());
    }

    @Test
    void passesThroughExistingApiResponse() throws Exception {
        mockMvc.perform(get("/test/response"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.traceId").value("explicit-trace"))
            .andExpect(jsonPath("$.data.value").value("response"));
    }

    @Test
    void convertsApiExceptionWithRealStatus() throws Exception {
        mockMvc.perform(get("/test/error"))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.success").value(false))
            .andExpect(jsonPath("$.code").value(40401))
            .andExpect(jsonPath("$.message").value("order not found"));
    }

    @Test
    void skipApiResponseDoesNotDisableErrorConversion() throws Exception {
        mockMvc.perform(get("/test/skip-error"))
            .andExpect(status().isNotFound())
            .andExpect(header().exists("X-Request-Id"))
            .andExpect(jsonPath("$.success").value(false))
            .andExpect(jsonPath("$.code").value(40401));
    }

    @Test
    void convertsMissingParameterTo400WithoutRawMessage() throws Exception {
        mockMvc.perform(get("/test/required"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.success").value(false))
            .andExpect(jsonPath("$.code").value(400))
            .andExpect(jsonPath("$.message").value("\u8BF7\u6C42\u53C2\u6570\u9519\u8BEF"));
    }

    @Test
    void passesThroughNonSuccessJsonWithoutWrapping() throws Exception {
        mockMvc.perform(get("/test/bad-request"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.value").value("bad-request"))
            .andExpect(jsonPath("$.success").doesNotExist());
    }

    @Test
    void convertsMissingHeaderTo400() throws Exception {
        mockMvc.perform(get("/test/header"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.success").value(false))
            .andExpect(jsonPath("$.code").value(400))
            .andExpect(jsonPath("$.message").value("\u8BF7\u6C42\u53C2\u6570\u9519\u8BEF"));
    }

    @Test
    void errorBodyAndHeaderShareTraceId() throws Exception {
        MvcResult result = mockMvc.perform(get("/test/error"))
            .andExpect(status().isNotFound())
            .andReturn();

        String headerTraceId = result.getResponse().getHeader("X-Request-Id");
        String bodyTraceId = JsonPath.read(
            result.getResponse().getContentAsString(),
            "$.traceId"
        );
        assertThat(headerTraceId).isNotBlank().isEqualTo(bodyTraceId);
    }

    @Test
    void reusesAndRestoresPreExistingMdcTraceId() throws Exception {
        MDC.put("traceId", "existing-trace");
        try {
            MvcResult result = mockMvc.perform(get("/test/ok"))
                .andExpect(status().isOk())
                .andReturn();

            assertThat(result.getResponse().getHeader("X-Request-Id"))
                .isEqualTo("existing-trace");
            assertThat(JsonPath.<String>read(
                result.getResponse().getContentAsString(),
                "$.traceId"
            )).isEqualTo("existing-trace");
            assertThat(MDC.get("traceId")).isEqualTo("existing-trace");
        } finally {
            MDC.remove("traceId");
        }
    }
}
