package io.github.jacksonhua.lastjava.common.exception;

import java.util.Objects;

/**
 * Exception carrying user-owned error metadata and an explicit HTTP status.
 */
public class ApiException extends RuntimeException {

    private final ErrorCode errorCode;
    private final int httpStatus;

    public ApiException(ErrorCode errorCode, int httpStatus) {
        this(errorCode, httpStatus, null);
    }

    public ApiException(ErrorCode errorCode, int httpStatus, Throwable cause) {
        super(requireMessage(errorCode), cause);

        if (httpStatus < 100 || httpStatus > 599) {
            throw new IllegalArgumentException("httpStatus must be between 100 and 599");
        }

        this.errorCode = errorCode;
        this.httpStatus = httpStatus;
    }

    public ErrorCode getErrorCode() {
        return errorCode;
    }

    public int getHttpStatus() {
        return httpStatus;
    }

    private static String requireMessage(ErrorCode errorCode) {
        Objects.requireNonNull(errorCode, "errorCode must not be null");
        return Objects.requireNonNull(errorCode.getMessage(), "errorCode.message must not be null");
    }
}
