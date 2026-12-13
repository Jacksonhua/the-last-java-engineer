package io.github.jacksonhua.lastjava.starter.web;

import io.github.jacksonhua.lastjava.common.web.ApiResponse;
import io.github.jacksonhua.lastjava.common.web.SkipApiResponse;
import java.io.InputStream;
import java.io.OutputStream;
import javax.servlet.http.HttpServletRequest;
import org.springframework.core.MethodParameter;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.converter.json.AbstractJackson2HttpMessageConverter;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.http.server.ServletServerHttpRequest;
import org.springframework.http.server.ServletServerHttpResponse;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseBodyAdvice;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

@ControllerAdvice
public class ApiResponseBodyAdvice implements ResponseBodyAdvice<Object> {

    private final LegacyWebProperties properties;
    private final AntPathMatcher pathMatcher = new AntPathMatcher();

    public ApiResponseBodyAdvice(LegacyWebProperties properties) {
        this.properties = properties;
    }

    @Override
    public boolean supports(
        MethodParameter returnType,
        Class<? extends HttpMessageConverter<?>> converterType
    ) {
        if (!AbstractJackson2HttpMessageConverter.class.isAssignableFrom(converterType)) {
            return false;
        }

        Class<?> type = returnType.getParameterType();
        if (Void.TYPE.equals(type)
            || ApiResponse.class.isAssignableFrom(type)
            || ResponseEntity.class.isAssignableFrom(type)
            || Resource.class.isAssignableFrom(type)
            || StreamingResponseBody.class.isAssignableFrom(type)
            || InputStream.class.isAssignableFrom(type)
            || OutputStream.class.isAssignableFrom(type)
            || type.isArray()) {
            return false;
        }

        return !returnType.hasMethodAnnotation(SkipApiResponse.class)
            && !AnnotatedElementUtils.hasAnnotation(
                returnType.getContainingClass(),
                SkipApiResponse.class
            );
    }

    @Override
    public Object beforeBodyWrite(
        Object body,
        MethodParameter returnType,
        MediaType selectedContentType,
        Class<? extends HttpMessageConverter<?>> selectedConverterType,
        ServerHttpRequest request,
        ServerHttpResponse response
    ) {
        if (body instanceof ApiResponse || isNonSuccess(response) || isExcluded(request)) {
            return body;
        }

        String traceId = TraceContext.newTraceId();
        if (request instanceof ServletServerHttpRequest) {
            HttpServletRequest servletRequest =
                ((ServletServerHttpRequest) request).getServletRequest();
            traceId = TraceContext.current(servletRequest);
        }

        return ApiResponse.success(
            properties.getResponse().getSuccessCode(),
            properties.getResponse().getSuccessMessage(),
            body,
            traceId
        );
    }

    private boolean isNonSuccess(ServerHttpResponse response) {
        if (response instanceof ServletServerHttpResponse) {
            int status = ((ServletServerHttpResponse) response).getServletResponse().getStatus();
            return status >= 400;
        }
        return false;
    }

    private boolean isExcluded(ServerHttpRequest request) {
        String path = lookupPath(request);
        for (String pattern : properties.getResponse().getExcludePaths()) {
            if (pathMatcher.match(pattern, path)) {
                return true;
            }
        }
        return false;
    }

    private String lookupPath(ServerHttpRequest request) {
        if (request instanceof ServletServerHttpRequest) {
            HttpServletRequest servletRequest =
                ((ServletServerHttpRequest) request).getServletRequest();
            String requestUri = servletRequest.getRequestURI();
            String contextPath = servletRequest.getContextPath();
            if (contextPath != null && !contextPath.isEmpty()
                && requestUri.startsWith(contextPath)) {
                return requestUri.substring(contextPath.length());
            }
            return requestUri;
        }
        return request.getURI().getPath();
    }
}
