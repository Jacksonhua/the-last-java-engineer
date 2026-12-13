package io.github.jacksonhua.lastjava.starter.web.support;

import io.github.jacksonhua.lastjava.common.exception.ApiException;
import io.github.jacksonhua.lastjava.common.exception.ErrorCode;
import io.github.jacksonhua.lastjava.common.web.ApiResponse;
import io.github.jacksonhua.lastjava.common.web.SkipApiResponse;
import java.util.Collections;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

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

    @GetMapping("/response")
    public ApiResponse<Map<String, String>> response() {
        return ApiResponse.success(Collections.singletonMap("value", "response"), "explicit-trace");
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

    @PostMapping("/create")
    public Map<String, String> create(@RequestBody Map<String, String> body) {
        return body;
    }

    @GetMapping("/header")
    public Map<String, String> header(@RequestHeader("X-Required") String value) {
        return Collections.singletonMap("value", value);
    }
}
