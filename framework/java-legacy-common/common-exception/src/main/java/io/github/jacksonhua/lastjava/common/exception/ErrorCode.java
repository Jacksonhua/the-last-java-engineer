package io.github.jacksonhua.lastjava.common.exception;

/**
 * User-owned error metadata. HTTP status is intentionally not part of this type.
 */
public interface ErrorCode {

    int getCode();

    String getMessage();
}
