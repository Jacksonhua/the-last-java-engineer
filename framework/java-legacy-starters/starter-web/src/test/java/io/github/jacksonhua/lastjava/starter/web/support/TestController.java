package io.github.jacksonhua.lastjava.starter.web.support;

import io.github.jacksonhua.lastjava.common.exception.ApiException;
import io.github.jacksonhua.lastjava.common.exception.ErrorCode;
import io.github.jacksonhua.lastjava.common.web.ApiResponse;
import io.github.jacksonhua.lastjava.common.web.SkipApiResponse;
import java.util.Collections;
import java.util.Map;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpStatus;
import org.springframework.web.HttpMediaTypeNotAcceptableException;
import org.springframework.web.bind.MissingPathVariableException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.request.async.AsyncRequestTimeoutException;

@RestController
@RequestMapping("/test")
public class TestController {

    private enum TestError implements ErrorCode {
        ORDER_NOT_FOUND(40401, "order not found");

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

    @GetMapping("/ok")
    public Map<String, String> ok() {
        return Collections.singletonMap("value", "ok");
    }

    @SkipApiResponse
    @GetMapping("/raw")
    public Map<String, String> raw() {
        return Collections.singletonMap("value", "raw");
    }

    @SkipApiResponse
    @GetMapping("/skip-response")
    public ApiResponse<Map<String, String>> skipResponse() {
        return ApiResponse.success(
            8,
            "skipped response",
            Collections.singletonMap("value", "skip-response"),
            "stale-skip-trace"
        );
    }

    @GetMapping("/response")
    public ApiResponse<Map<String, String>> response() {
        return ApiResponse.success(
            7,
            "explicit success",
            Collections.singletonMap("value", "response"),
            "explicit-trace"
        );
    }

    @GetMapping("/response-failure")
    public ApiResponse<Map<String, String>> responseFailure() {
        return ApiResponse.failure(40901, "explicit failure", "stale-trace");
    }

    @GetMapping("/object-array")
    public Object objectArray() {
        return new String[] {"first", "second"};
    }

    @GetMapping("/error")
    public Map<String, String> error() {
        throw new ApiException(TestError.ORDER_NOT_FOUND, 404);
    }

    @SkipApiResponse
    @GetMapping("/skip-error")
    public Map<String, String> skipError() {
        throw new ApiException(TestError.ORDER_NOT_FOUND, 404);
    }

    @GetMapping("/excluded")
    public Map<String, String> excluded() {
        return Collections.singletonMap("value", "excluded");
    }

    @GetMapping("/excluded/response")
    public ApiResponse<Map<String, String>> excludedResponse() {
        return ApiResponse.success(
            9,
            "excluded response",
            Collections.singletonMap("value", "excluded-response"),
            "stale-excluded-trace"
        );
    }

    @GetMapping("/mapped")
    public Map<String, String> mapped() {
        throw new IllegalArgumentException("internal detail must not leak");
    }

    @GetMapping("/required")
    public Map<String, String> required(@RequestParam String value) {
        return Collections.singletonMap("value", value);
    }

    @ResponseStatus(HttpStatus.BAD_REQUEST)
    @GetMapping("/bad-request")
    public Map<String, String> badRequest() {
        return Collections.singletonMap("value", "bad-request");
    }

    @ResponseStatus(HttpStatus.SEE_OTHER)
    @GetMapping("/redirect")
    public Map<String, String> redirect() {
        return Collections.singletonMap("value", "redirect");
    }

    @GetMapping("/not-acceptable")
    public Map<String, String> notAcceptable()
        throws HttpMediaTypeNotAcceptableException {
        throw new HttpMediaTypeNotAcceptableException("not acceptable");
    }

    @GetMapping("/async-timeout")
    public Map<String, String> asyncTimeout() {
        throw new AsyncRequestTimeoutException();
    }

    @GetMapping("/response-status")
    public Map<String, String> responseStatus() {
        throw new TeapotException();
    }

    @GetMapping("/missing-path-variable")
    public Map<String, String> missingPathVariable()
        throws NoSuchMethodException, MissingPathVariableException {
        MethodParameter parameter = new MethodParameter(
            getClass().getDeclaredMethod("missingPathVariable"),
            -1
        );
        throw new MissingPathVariableException("id", parameter);
    }

    @PostMapping("/create")
    public Map<String, String> create(@RequestBody Map<String, String> body) {
        return body;
    }

    @GetMapping("/header")
    public Map<String, String> header(@RequestHeader("X-Required") String value) {
        return Collections.singletonMap("value", value);
    }

    @ResponseStatus(HttpStatus.I_AM_A_TEAPOT)
    static class TeapotException extends RuntimeException {
    }
}
