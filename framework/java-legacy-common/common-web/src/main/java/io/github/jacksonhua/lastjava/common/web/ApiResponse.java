package io.github.jacksonhua.lastjava.common.web;

import java.util.Objects;

/**
 * Immutable response envelope shared by all HTTP API outcomes.
 */
public final class ApiResponse<T> {

    private static final int DEFAULT_SUCCESS_CODE = 0;
    private static final String DEFAULT_SUCCESS_MESSAGE = "\u8BF7\u6C42\u6210\u529F";

    private final boolean success;
    private final int code;
    private final String message;
    private final T data;
    private final String traceId;

    private ApiResponse(boolean success, int code, String message, T data, String traceId) {
        this.success = success;
        this.code = code;
        this.message = Objects.requireNonNull(message, "message must not be null");
        this.data = data;
        this.traceId = Objects.requireNonNull(traceId, "traceId must not be null");
    }

    public static <T> ApiResponse<T> success(T data, String traceId) {
        return success(DEFAULT_SUCCESS_CODE, DEFAULT_SUCCESS_MESSAGE, data, traceId);
    }

    public static <T> ApiResponse<T> success(int code, String message, T data, String traceId) {
        return new ApiResponse<T>(true, code, message, data, traceId);
    }

    public static <T> ApiResponse<T> failure(int code, String message, String traceId) {
        return new ApiResponse<T>(false, code, message, null, traceId);
    }

    public boolean isSuccess() {
        return success;
    }

    public int getCode() {
        return code;
    }

    public String getMessage() {
        return message;
    }

    public T getData() {
        return data;
    }

    public String getTraceId() {
        return traceId;
    }
}
