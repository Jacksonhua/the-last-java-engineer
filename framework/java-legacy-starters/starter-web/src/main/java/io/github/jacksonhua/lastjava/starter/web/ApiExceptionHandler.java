package io.github.jacksonhua.lastjava.starter.web;

import io.github.jacksonhua.lastjava.common.exception.ApiException;
import io.github.jacksonhua.lastjava.common.exception.ErrorCode;
import io.github.jacksonhua.lastjava.common.exception.ErrorCodeResolver;
import io.github.jacksonhua.lastjava.common.web.ApiResponse;
import javax.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BindException;
import org.springframework.web.HttpMediaTypeNotAcceptableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MissingPathVariableException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.ServletRequestBindingException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.context.request.async.AsyncRequestTimeoutException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.NoHandlerFoundException;

@RestControllerAdvice
public class ApiExceptionHandler {

    private final LegacyWebProperties properties;
    private final ObjectProvider<ErrorCodeResolver> resolvers;

    public ApiExceptionHandler(
        LegacyWebProperties properties,
        ObjectProvider<ErrorCodeResolver> resolvers
    ) {
        this.properties = properties;
        this.resolvers = resolvers;
    }

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ApiResponse<Void>> handleApiException(
        ApiException exception,
        HttpServletRequest request
    ) {
        return buildResponse(
            exception.getErrorCode(),
            exception.getHttpStatus(),
            request,
            true
        );
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleException(
        Exception exception,
        HttpServletRequest request
    ) {
        int status = resolveStatus(exception);
        ErrorCode resolved = resolveErrorCode(exception);
        ErrorCode errorCode = resolved == null
            ? new SimpleErrorCode(status, properties.getError().findMessage(status))
            : resolved;
        return buildResponse(errorCode, status, request, resolved != null);
    }

    private ResponseEntity<ApiResponse<Void>> buildResponse(
        ErrorCode errorCode,
        int status,
        HttpServletRequest request,
        boolean fixed200Eligible
    ) {
        int responseStatus = fixed200Eligible
            && properties.getResponse().getMode() == ResponseMode.FIXED_200
            ? 200
            : status;
        ApiResponse<Void> body = ApiResponse.failure(
            errorCode.getCode(),
            errorCode.getMessage(),
            TraceContext.current(request)
        );
        return ResponseEntity.status(responseStatus).body(body);
    }

    private ErrorCode resolveErrorCode(Exception exception) {
        for (ErrorCodeResolver resolver : resolvers) {
            ErrorCode resolved = resolver.resolve(exception);
            if (resolved != null) {
                return resolved;
            }
        }
        return null;
    }

    private int resolveStatus(Exception exception) {
        if (exception instanceof ResponseStatusException) {
            return ((ResponseStatusException) exception).getStatus().value();
        }
        if (exception instanceof MissingPathVariableException) {
            return 500;
        }
        if (exception instanceof AsyncRequestTimeoutException) {
            return 503;
        }
        if (exception instanceof HttpMediaTypeNotAcceptableException) {
            return 406;
        }
        if (exception instanceof NoHandlerFoundException) {
            return 404;
        }
        if (exception instanceof HttpRequestMethodNotSupportedException) {
            return 405;
        }
        if (exception instanceof HttpMediaTypeNotSupportedException) {
            return 415;
        }
        ResponseStatus responseStatus = AnnotatedElementUtils.findMergedAnnotation(
            exception.getClass(),
            ResponseStatus.class
        );
        if (responseStatus != null) {
            return responseStatus.code().value();
        }
        if (exception instanceof BindException
            || exception instanceof HttpMessageNotReadableException
            || exception instanceof MissingServletRequestParameterException
            || exception instanceof ServletRequestBindingException
            || exception instanceof MethodArgumentTypeMismatchException) {
            return 400;
        }
        return 500;
    }

    private static final class SimpleErrorCode implements ErrorCode {
        private final int code;
        private final String message;

        private SimpleErrorCode(int code, String message) {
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
}
