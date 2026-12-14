package io.github.jacksonhua.lastjava.sample.web.support;

import io.github.jacksonhua.lastjava.common.exception.ApiException;
import io.github.jacksonhua.lastjava.common.exception.ErrorCode;
import java.util.Collections;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/mode")
public class ModeTestController {

    private enum ModeError implements ErrorCode {
        CONFLICT(40901, "mode conflict");

        private final int code;
        private final String message;

        ModeError(int code, String message) {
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

    @GetMapping("/error")
    public Map<String, String> error() {
        throw new ApiException(ModeError.CONFLICT, 409);
    }
}
