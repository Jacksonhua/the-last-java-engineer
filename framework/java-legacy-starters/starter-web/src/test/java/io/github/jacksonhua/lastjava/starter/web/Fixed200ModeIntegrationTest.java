package io.github.jacksonhua.lastjava.starter.web;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.github.jacksonhua.lastjava.common.exception.ErrorCode;
import io.github.jacksonhua.lastjava.common.exception.ErrorCodeResolver;
import io.github.jacksonhua.lastjava.starter.web.support.TestApplication;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(
    classes = {
        TestApplication.class,
        Fixed200ModeIntegrationTest.ResolverConfiguration.class
    },
    properties = "java-legacy.web.response.mode=FIXED_200"
)
@AutoConfigureMockMvc
class Fixed200ModeIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void convertsHandledApiExceptionToHttp200() throws Exception {
        mockMvc.perform(get("/test/error"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.success").value(false))
            .andExpect(jsonPath("$.code").value(40401))
            .andExpect(jsonPath("$.message").value("order not found"));
    }

    @Test
    void convertsResolverMappedExceptionToHttp200() throws Exception {
        mockMvc.perform(get("/test/mapped"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.success").value(false))
            .andExpect(jsonPath("$.code").value(40901))
            .andExpect(jsonPath("$.message").value("mapped exception"));
    }

    @Test
    void keepsRealStatusForUnsupportedMethod() throws Exception {
        mockMvc.perform(get("/test/create"))
            .andExpect(status().isMethodNotAllowed())
            .andExpect(jsonPath("$.success").value(false))
            .andExpect(jsonPath("$.code").value(405));
    }

    @Test
    void keepsRealStatusForUnsupportedContentType() throws Exception {
        mockMvc.perform(
                post("/test/create")
                    .contentType(MediaType.TEXT_PLAIN)
                    .content("not-json")
            )
            .andExpect(status().isUnsupportedMediaType())
            .andExpect(jsonPath("$.success").value(false))
            .andExpect(jsonPath("$.code").value(415));
    }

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
}
