package io.github.jacksonhua.lastjava.common.exception;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class ErrorCodeResolverTest {

    private enum TestError implements ErrorCode {
        MAPPED(410, "mapped");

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
    void resolvesMappedThrowable() {
        IllegalArgumentException failure = new IllegalArgumentException("bad input");
        ErrorCodeResolver resolver = throwable -> throwable == failure ? TestError.MAPPED : null;

        assertThat(resolver.resolve(failure)).isSameAs(TestError.MAPPED);
    }

    @Test
    void nullMeansNoMapping() {
        ErrorCodeResolver resolver = throwable -> null;

        assertThat(resolver.resolve(new IllegalStateException("unmapped"))).isNull();
    }
}
