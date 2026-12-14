package io.github.jacksonhua.lastjava.starter.web;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "java-legacy.web")
public class LegacyWebProperties {

    private final Response response = new Response();
    private final Trace trace = new Trace();
    private final Error error = new Error();

    public Response getResponse() {
        return response;
    }

    public Trace getTrace() {
        return trace;
    }

    public Error getError() {
        return error;
    }

    public static class Response {
        private ResponseMode mode = ResponseMode.STANDARD;
        private int successCode = 0;
        private String successMessage = "\u8BF7\u6C42\u6210\u529F";
        private List<String> excludePaths = new ArrayList<String>();

        public ResponseMode getMode() {
            return mode;
        }

        public void setMode(ResponseMode mode) {
            this.mode = mode;
        }

        public int getSuccessCode() {
            return successCode;
        }

        public void setSuccessCode(int successCode) {
            this.successCode = successCode;
        }

        public String getSuccessMessage() {
            return successMessage;
        }

        public void setSuccessMessage(String successMessage) {
            this.successMessage = successMessage;
        }

        public List<String> getExcludePaths() {
            return excludePaths;
        }

        public void setExcludePaths(List<String> excludePaths) {
            this.excludePaths = excludePaths;
        }
    }

    public static class Trace {
        private String headerName = "X-Request-Id";
        private boolean trustIncomingHeader = false;

        public String getHeaderName() {
            return headerName;
        }

        public void setHeaderName(String headerName) {
            this.headerName = headerName;
        }

        public boolean isTrustIncomingHeader() {
            return trustIncomingHeader;
        }

        public void setTrustIncomingHeader(boolean trustIncomingHeader) {
            this.trustIncomingHeader = trustIncomingHeader;
        }
    }

    public static class Error {
        private Map<Integer, String> messages = new LinkedHashMap<Integer, String>();

        public Error() {
            messages.put(400, "\u8BF7\u6C42\u53C2\u6570\u9519\u8BEF");
            messages.put(401, "\u672A\u8BA4\u8BC1");
            messages.put(403, "\u65E0\u8BBF\u95EE\u6743\u9650");
            messages.put(404, "\u8D44\u6E90\u4E0D\u5B58\u5728");
            messages.put(405, "\u8BF7\u6C42\u65B9\u6CD5\u4E0D\u652F\u6301");
            messages.put(415, "\u4E0D\u652F\u6301\u7684\u5A92\u4F53\u7C7B\u578B");
            messages.put(500, "\u7CFB\u7EDF\u5F02\u5E38");
        }

        public Map<Integer, String> getMessages() {
            return messages;
        }

        public void setMessages(Map<Integer, String> messages) {
            this.messages = messages;
        }

        public String findMessage(int status) {
            String message = messages.get(status);
            return message == null ? "\u8BF7\u6C42\u5931\u8D25" : message;
        }
    }
}
