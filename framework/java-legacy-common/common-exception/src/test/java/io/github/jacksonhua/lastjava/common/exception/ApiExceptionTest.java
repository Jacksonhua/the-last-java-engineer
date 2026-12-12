package io.github.jacksonhua.lastjava.common.exception;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class ApiExceptionTest {

    private enum TestError implements ErrorCode {
        RESOURCE_NOT_FOUND(404, "resource not found");

        private final int code;
        private final String message;

        TestError(int code, String message) {
            this.code = code;
            this.message = message;
        }

        @Override
        public int getCode() {
            return code;
        }

        @Override
        public String getMessage() {
            return message;
        }
    }

    @Test
    void exposesErrorCodeMessageAndHttpStatus() {
        ApiException exception = new ApiException(TestError.RESOURCE_NOT_FOUND, 404);

        assertThat(exception.getErrorCode()).isSameAs(TestError.RESOURCE_NOT_FOUND);
        assertThat(exception.getHttpStatus()).isEqualTo(404);
        assertThat(exception.getMessage()).isEqualTo("resource not found");
    }

    @Test
    void preservesCause() {
        IllegalStateException cause = new IllegalStateException("storage unavailable");
        ApiException exception = new ApiException(TestError.RESOURCE_NOT_FOUND, 503, cause);

        assertThat(exception.getCause()).isSameAs(cause);
    }

    @Test
    void rejectsNullErrorCode() {
        assertThatThrownBy(() -> new ApiException(null, 500))
            .isInstanceOf(NullPointerException.class)
            .hasMessage("errorCode must not be null");
    }

    @Test
    void rejectsNullErrorMessage() {
        ErrorCode brokenErrorCode = new ErrorCode() {
            @Override
            public int getCode() {
                return 500;
            }

            @Override
            public String getMessage() {
                return null;
            }
        };

        assertThatThrownBy(() -> new ApiException(brokenErrorCode, 500))
            .isInstanceOf(NullPointerException.class)
            .hasMessage("errorCode.message must not be null");
    }

    @Test
    void rejectsOutOfRangeHttpStatus() {
        assertThatThrownBy(() -> new ApiException(TestError.RESOURCE_NOT_FOUND, 99))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("httpStatus must be between 100 and 599");
        assertThatThrownBy(() -> new ApiException(TestError.RESOURCE_NOT_FOUND, 600))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("httpStatus must be between 100 and 599");
    }
}
