package io.github.jacksonhua.lastjava.starter.web;

import java.util.UUID;
import java.util.regex.Pattern;
import javax.servlet.http.HttpServletRequest;

final class TraceContext {

    static final String MDC_KEY = "traceId";
    static final String REQUEST_ATTRIBUTE = TraceContext.class.getName() + ".traceId";
    private static final Pattern VALID_TRACE_ID =
        Pattern.compile("[A-Za-z0-9][A-Za-z0-9._:-]{0,127}");

    private TraceContext() {
    }

    static String newTraceId() {
        return UUID.randomUUID().toString().replace("-", "");
    }

    static boolean isValid(String traceId) {
        return traceId != null && VALID_TRACE_ID.matcher(traceId).matches();
    }

    static String current(HttpServletRequest request) {
        Object traceId = request.getAttribute(REQUEST_ATTRIBUTE);
        return traceId instanceof String ? (String) traceId : newTraceId();
    }
}
