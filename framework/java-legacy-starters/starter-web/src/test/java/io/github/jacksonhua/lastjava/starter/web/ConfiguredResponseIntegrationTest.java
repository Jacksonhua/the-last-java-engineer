package io.github.jacksonhua.lastjava.starter.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import io.github.jacksonhua.lastjava.common.exception.ErrorCode;
import io.github.jacksonhua.lastjava.common.exception.ErrorCodeResolver;
import io.github.jacksonhua.lastjava.starter.web.support.TestApplication;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest(
    classes = {
        TestApplication.class,
        ConfiguredResponseIntegrationTest.ResolverConfiguration.class
    },
    properties = {
        "java-legacy.web.response.success-code=7",
        "java-legacy.web.response.success-message=configured success",
        "java-legacy.web.response.exclude-paths=/test/excluded/**",
        "java-legacy.web.error.messages.400=configured bad request"
    }
)
@AutoConfigureMockMvc
class ConfiguredResponseIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @TestConfiguration
    static class ResolverConfiguration {

        @Bean
        ErrorCodeResolver errorCodeResolver() {
            return throwable -> throwable instanceof IllegalArgumentException
                ? new ErrorCode() {
                    @Override
                    public int getCode() {
                        return 40901;
                    }

                    @Override
                    public String getMessage() {
                        return "mapped exception";
                    }
                }
                : null;
        }
    }

    @Test
    void appliesConfiguredSuccessValues() throws Exception {
        mockMvc.perform(get("/test/ok"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(7))
            .andExpect(jsonPath("$.message").value("configured success"));
    }

    @Test
    void bypassesConfiguredExcludePath() throws Exception {
        mockMvc.perform(get("/test/excluded"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.value").value("excluded"))
            .andExpect(jsonPath("$.success").doesNotExist());
    }

    @Test
    void normalizesExcludedExistingApiResponseTraceId() throws Exception {
        MvcResult result = mockMvc.perform(get("/test/excluded/response"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.success").value(true))
            .andExpect(jsonPath("$.code").value(9))
            .andExpect(jsonPath("$.message").value("excluded response"))
            .andExpect(jsonPath("$.data.value").value("excluded-response"))
            .andReturn();

        String bodyTraceId = JsonPath.read(
            result.getResponse().getContentAsString(),
            "$.traceId"
        );
        assertThat(bodyTraceId)
            .isNotEqualTo("stale-excluded-trace")
            .isEqualTo(result.getResponse().getHeader("X-Request-Id"));
    }

    @Test
    void appliesConfiguredFallbackMessage() throws Exception {
        mockMvc.perform(get("/test/required"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.code").value(400))
            .andExpect(jsonPath("$.message").value("configured bad request"));
    }

    @Test
    void userResolverWinsAndRawExceptionMessageDoesNotLeak() throws Exception {
        MvcResult result = mockMvc.perform(get("/test/mapped"))
            .andExpect(status().isInternalServerError())
            .andExpect(jsonPath("$.code").value(40901))
            .andExpect(jsonPath("$.message").value("mapped exception"))
            .andReturn();

        assertThat((String) JsonPath.read(
            result.getResponse().getContentAsString(),
            "$.message"
        )).isEqualTo("mapped exception");
    }
}
