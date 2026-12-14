package io.github.jacksonhua.lastjava.starter.web;

import java.io.IOException;
import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

final class TraceIdFilter extends OncePerRequestFilter {

    private final LegacyWebProperties properties;

    TraceIdFilter(LegacyWebProperties properties) {
        this.properties = properties;
    }

    @Override
    protected void doFilterInternal(
        HttpServletRequest request,
        HttpServletResponse response,
        FilterChain filterChain
    ) throws ServletException, IOException {
        String previousTraceId = MDC.get(TraceContext.MDC_KEY);
        String traceId = resolveTraceId(request, previousTraceId);
        request.setAttribute(TraceContext.REQUEST_ATTRIBUTE, traceId);
        MDC.put(TraceContext.MDC_KEY, traceId);
        response.setHeader(properties.getTrace().getHeaderName(), traceId);

        try {
            filterChain.doFilter(request, response);
        } finally {
            if (previousTraceId == null) {
                MDC.remove(TraceContext.MDC_KEY);
            } else {
                MDC.put(TraceContext.MDC_KEY, previousTraceId);
            }
        }
    }

    private String resolveTraceId(HttpServletRequest request, String existingTraceId) {
        if (StringUtils.hasText(existingTraceId)) {
            return existingTraceId;
        }

        if (properties.getTrace().isTrustIncomingHeader()) {
            String incomingTraceId = request.getHeader(properties.getTrace().getHeaderName());
            if (TraceContext.isValid(incomingTraceId)) {
                return incomingTraceId;
            }
        }

        return TraceContext.newTraceId();
    }
}
