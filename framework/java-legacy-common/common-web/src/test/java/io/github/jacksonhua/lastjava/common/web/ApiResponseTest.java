package io.github.jacksonhua.lastjava.common.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class ApiResponseTest {

    @Test
    void successUsesDefaultCodeAndMessage() {
        ApiResponse<String> response = ApiResponse.success("payload", "trace-1");

        assertThat(response.isSuccess()).isTrue();
        assertThat(response.getCode()).isZero();
        assertThat(response.getMessage()).isEqualTo("\u8BF7\u6C42\u6210\u529F");
        assertThat(response.getData()).isEqualTo("payload");
        assertThat(response.getTraceId()).isEqualTo("trace-1");
    }

    @Test
    void successSupportsCustomCodeAndMessage() {
        ApiResponse<String> response = ApiResponse.success(7, "stored", "payload", "trace-2");

        assertThat(response.isSuccess()).isTrue();
        assertThat(response.getCode()).isEqualTo(7);
        assertThat(response.getMessage()).isEqualTo("stored");
        assertThat(response.getData()).isEqualTo("payload");
        assertThat(response.getTraceId()).isEqualTo("trace-2");
    }

    @Test
    void failureHasNoData() {
        ApiResponse<String> response = ApiResponse.failure(404, "resource not found", "trace-3");

        assertThat(response.isSuccess()).isFalse();
        assertThat(response.getCode()).isEqualTo(404);
        assertThat(response.getMessage()).isEqualTo("resource not found");
        assertThat(response.getData()).isNull();
        assertThat(response.getTraceId()).isEqualTo("trace-3");
    }

    @Test
    void rejectsNullMessage() {
        assertThatThrownBy(() -> ApiResponse.success(0, null, "payload", "trace-4"))
            .isInstanceOf(NullPointerException.class)
            .hasMessage("message must not be null");
    }

    @Test
    void rejectsNullTraceId() {
        assertThatThrownBy(() -> ApiResponse.failure(500, "error", null))
            .isInstanceOf(NullPointerException.class)
            .hasMessage("traceId must not be null");
    }

    @Test
    void allowsNullSuccessData() {
        ApiResponse<Object> response = ApiResponse.success(null, "trace-5");

        assertThat(response.isSuccess()).isTrue();
        assertThat(response.getData()).isNull();
    }
}
