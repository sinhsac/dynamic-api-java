package io.github.sinhsac.dynamicapi;

import java.util.Collections;
import java.util.Map;

/**
 * Pluggable HTTP transport interface (defaults to JDK 11 HttpClient, easily mocked in unit tests).
 */
@FunctionalInterface
public interface HttpTransport {
    Response send(String method, String url, Map<String, String> headers, String body);

    final class Response {
        private final int status;
        private final Map<String, String> headers;
        private final String body;

        public Response(int status, Map<String, String> headers, String body) {
            this.status = status;
            this.headers = headers != null ? headers : Collections.emptyMap();
            this.body = body != null ? body : "";
        }

        public int getStatus() {
            return status;
        }

        public Map<String, String> getHeaders() {
            return headers;
        }

        public String getBody() {
            return body;
        }
    }
}
