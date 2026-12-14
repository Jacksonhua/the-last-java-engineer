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
import org.springframework.http.HttpStatus;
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
    void normalizesSkippedExistingApiResponseTraceId() throws Exception {
        MvcResult result = mockMvc.perform(get("/test/skip-response"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.success").value(true))
            .andExpect(jsonPath("$.code").value(8))
            .andExpect(jsonPath("$.message").value("skipped response"))
            .andExpect(jsonPath("$.data.value").value("skip-response"))
            .andReturn();

        String bodyTraceId = JsonPath.read(
            result.getResponse().getContentAsString(),
            "$.traceId"
        );
        assertThat(bodyTraceId)
            .isNotEqualTo("stale-skip-trace")
            .isEqualTo(result.getResponse().getHeader("X-Request-Id"));
    }

    @Test
    void normalizesExistingApiResponseTraceIdAcrossBodyHeaderAndMdc() throws Exception {
        MDC.put("traceId", "current-request-trace");
        try {
            MvcResult result = mockMvc.perform(get("/test/response"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.code").value(7))
                .andExpect(jsonPath("$.message").value("explicit success"))
                .andExpect(jsonPath("$.data.value").value("response"))
                .andReturn();

            String bodyTraceId = JsonPath.read(
                result.getResponse().getContentAsString(),
                "$.traceId"
            );
            assertThat(result.getResponse().getHeader("X-Request-Id"))
                .isEqualTo("current-request-trace");
            assertThat(bodyTraceId).isEqualTo("current-request-trace");
            assertThat(MDC.get("traceId")).isEqualTo("current-request-trace");
        } finally {
            MDC.remove("traceId");
        }
    }

    @Test
    void normalizesExistingFailureApiResponseTraceId() throws Exception {
        MvcResult result = mockMvc.perform(get("/test/response-failure"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.success").value(false))
            .andExpect(jsonPath("$.code").value(40901))
            .andExpect(jsonPath("$.message").value("explicit failure"))
            .andReturn();

        String bodyTraceId = JsonPath.read(
            result.getResponse().getContentAsString(),
            "$.traceId"
        );
        assertThat(bodyTraceId)
            .isNotEqualTo("stale-trace")
            .isEqualTo(result.getResponse().getHeader("X-Request-Id"));
    }

    @Test
    void passesThroughObjectDeclaredArray() throws Exception {
        mockMvc.perform(get("/test/object-array"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(2))
            .andExpect(jsonPath("$[0]").value("first"))
            .andExpect(jsonPath("$[1]").value("second"));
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
    void passesThrough3xxJsonWithoutWrapping() throws Exception {
        mockMvc.perform(get("/test/redirect"))
            .andExpect(status().is(HttpStatus.SEE_OTHER.value()))
            .andExpect(jsonPath("$.value").value("redirect"))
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
    void preservesNotAcceptableStatus() throws Exception {
        mockMvc.perform(get("/test/not-acceptable"))
            .andExpect(status().isNotAcceptable())
            .andExpect(jsonPath("$.success").value(false))
            .andExpect(jsonPath("$.code").value(406));
    }

    @Test
    void preservesAsyncTimeoutStatus() throws Exception {
        mockMvc.perform(get("/test/async-timeout"))
            .andExpect(status().isServiceUnavailable())
            .andExpect(jsonPath("$.success").value(false))
            .andExpect(jsonPath("$.code").value(503));
    }

    @Test
    void usesResponseStatusAnnotationForFallbackStatus() throws Exception {
        mockMvc.perform(get("/test/response-status"))
            .andExpect(status().is(HttpStatus.I_AM_A_TEAPOT.value()))
            .andExpect(jsonPath("$.success").value(false))
            .andExpect(jsonPath("$.code").value(418));
    }

    @Test
    void mapsMissingPathVariableTo500() throws Exception {
        mockMvc.perform(get("/test/missing-path-variable"))
            .andExpect(status().isInternalServerError())
            .andExpect(jsonPath("$.success").value(false))
            .andExpect(jsonPath("$.code").value(500));
    }

    @Test
    void convertsUnmappedExceptionToGeneric500() throws Exception {
        MvcResult result = mockMvc.perform(get("/test/mapped"))
            .andExpect(status().isInternalServerError())
            .andExpect(jsonPath("$.success").value(false))
            .andExpect(jsonPath("$.code").value(500))
            .andExpect(jsonPath("$.message").value("\u7CFB\u7EDF\u5F02\u5E38"))
            .andReturn();

        assertThat(result.getResponse().getContentAsString())
            .doesNotContain("internal detail must not leak");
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
