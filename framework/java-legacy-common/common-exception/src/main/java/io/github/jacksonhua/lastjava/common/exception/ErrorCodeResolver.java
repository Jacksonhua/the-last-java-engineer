package io.github.jacksonhua.lastjava.common.exception;

/**
 * Maps a framework-thrown exception to application-owned error metadata.
 * Returning {@code null} means that no mapping exists.
 */
@FunctionalInterface
public interface ErrorCodeResolver {

    ErrorCode resolve(Throwable throwable);
}
