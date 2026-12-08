package io.github.sinhsac.dynamicapi;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Official Java 11+ SDK for Dynamic API Platform.
 */
public class DynamicApiClient {
    private static final Gson GSON = new Gson();

    private final String baseUrl;
    private String apiKey;
    private String token;
    private String projectId;
    private final Duration timeout;
    private final int retries;
    private final long retryDelayMs;
    private final Map<String, String> customHeaders;
    private final HttpTransport transport;

    private DynamicApiClient(Builder builder) {
        String cleaned = builder.baseUrl == null ? "" : builder.baseUrl.trim().replaceAll("/+$", "");
        if (cleaned.isEmpty()) {
            throw new DynamicApiException("DynamicApiClient requires a non-empty baseUrl", 0);
        }
        this.baseUrl = cleaned;
        this.apiKey = builder.apiKey;
        this.token = builder.token;
        this.projectId = (builder.projectId == null || builder.projectId.isEmpty()) ? "default" : builder.projectId;
        this.timeout = builder.timeout != null ? builder.timeout : Duration.ofSeconds(15);
        this.retries = Math.max(0, builder.retries);
        this.retryDelayMs = Math.max(50L, builder.retryDelayMs);
        this.customHeaders = new LinkedHashMap<>(builder.customHeaders);

        if (builder.transport != null) {
            this.transport = builder.transport;
        } else {
            HttpClient jdkClient = HttpClient.newBuilder()
                    .connectTimeout(Duration.ofSeconds(Math.min(5, Math.max(1, this.timeout.getSeconds()))))
                    .build();
            this.transport = (method, url, headers, body) -> executeJdkHttp(jdkClient, method, url, headers, body, this.timeout);
        }
    }

    public static Builder builder(String baseUrl) {
        return new Builder(baseUrl);
    }

    public static final class Builder {
        private final String baseUrl;
        private String apiKey;
        private String token;
        private String projectId = "default";
        private Duration timeout = Duration.ofSeconds(15);
        private int retries = 2;
        private long retryDelayMs = 400L;
        private final Map<String, String> customHeaders = new LinkedHashMap<>();
        private HttpTransport transport;

        private Builder(String baseUrl) {
            this.baseUrl = baseUrl;
        }

        public Builder apiKey(String apiKey) {
            this.apiKey = apiKey;
            return this;
        }

        public Builder token(String token) {
            this.token = token;
            return this;
        }

        public Builder projectId(String projectId) {
            this.projectId = projectId;
            return this;
        }

        public Builder timeout(Duration timeout) {
            this.timeout = timeout;
            return this;
        }

        public Builder retries(int retries) {
            this.retries = retries;
            return this;
        }

        public Builder retryDelayMs(long retryDelayMs) {
            this.retryDelayMs = retryDelayMs;
            return this;
        }

        public Builder header(String name, String value) {
            this.customHeaders.put(name, value);
            return this;
        }

        public Builder transport(HttpTransport transport) {
            this.transport = transport;
            return this;
        }

        public DynamicApiClient build() {
            return new DynamicApiClient(this);
        }
    }

    // ==================== Configuration Helpers ====================

    public String getBaseUrl() {
        return baseUrl;
    }

    public DynamicApiClient setToken(String token) {
        this.token = (token == null || token.isEmpty()) ? null : token;
        return this;
    }

    public String getToken() {
        return token;
    }

    public DynamicApiClient setApiKey(String apiKey) {
        this.apiKey = (apiKey == null || apiKey.isEmpty()) ? null : apiKey;
        return this;
    }

    public DynamicApiClient setProject(String projectId) {
        this.projectId = (projectId == null || projectId.isEmpty()) ? "default" : projectId;
        return this;
    }

    public String getProject() {
        return projectId;
    }

    public CollectionClient collection(String schema) {
        return new CollectionClient(this, schema);
    }

    // ==================== Health & Auth ====================

    public JsonObject health() {
        return request("GET", "/health", null, null, AuthMode.NONE, null, null, null);
    }

    public JsonObject getChallenge() {
        return request("GET", "/auth/challenge", null, null, AuthMode.NONE, null, null, null);
    }

    public JsonObject login(String username, String password) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("username", username);
        body.put("password", password);
        JsonObject res = request("POST", "/login", null, body, AuthMode.NONE, null, null, 0);
        if (res.has("token") && res.get("token").isJsonPrimitive()) {
            setToken(res.get("token").getAsString());
        }
        return res;
    }

    public JsonObject logout() {
        try {
            return request("POST", "/logout", null, null, AuthMode.JWT, null, null, 0);
        } finally {
            this.token = null;
        }
    }

    public JsonObject me() {
        return request("GET", "/me", null, null, AuthMode.JWT, null, null, null);
    }

    public JsonObject changePassword(String currentPassword, String newPassword) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("current_password", currentPassword);
        body.put("new_password", newPassword);
        JsonObject res = request("POST", "/me/password", null, body, AuthMode.JWT, null, null, 0);
        if (res.has("token") && res.get("token").isJsonPrimitive()) {
            setToken(res.get("token").getAsString());
        }
        return res;
    }

    // ==================== Public Analytics & Collector ====================

    public JsonObject track(String schema, Map<String, Object> data) {
        return track(schema, data, null);
    }

    public JsonObject track(String schema, Map<String, Object> data, String overrideApiKey) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("schema", schema);
        body.put("data", data);
        return request("POST", "/public/collect", null, body, AuthMode.API_KEY, overrideApiKey, null, null);
    }

    public JsonObject batch(List<Map<String, Object>> events) {
        return batch(events, null);
    }

    public JsonObject batch(List<Map<String, Object>> events, String overrideApiKey) {
        JsonObject result = new JsonObject();
        result.addProperty("ok", true);
        if (events == null || events.isEmpty()) {
            result.addProperty("inserted", 0);
            return result;
        }

        int totalInserted = 0;
        for (int i = 0; i < events.size(); i += 50) {
            List<Map<String, Object>> chunk = events.subList(i, Math.min(i + 50, events.size()));
            Map<String, Object> body = Collections.singletonMap("events", chunk);
            JsonObject res = request("POST", "/public/batch", null, body, AuthMode.API_KEY, overrideApiKey, null, null);
            totalInserted += (res.has("inserted") && res.get("inserted").isJsonPrimitive())
                    ? res.get("inserted").getAsInt()
                    : chunk.size();
        }
        result.addProperty("inserted", totalInserted);
        return result;
    }

    public String pixelUrl(String schema, String pageUrl, String title) {
        if (apiKey == null || apiKey.isEmpty()) {
            throw new DynamicApiException("Missing API Key for pixelUrl()", 401);
        }
        Map<String, String> q = new LinkedHashMap<>();
        q.put("api_key", apiKey);
        q.put("schema", (schema == null || schema.isEmpty()) ? "pageviews" : schema);
        if (pageUrl != null && !pageUrl.isEmpty()) q.put("url", pageUrl);
        if (title != null && !title.isEmpty()) q.put("t", title);
        return baseUrl + "/public/pixel.gif?" + encodeQuery(q);
    }

    // ==================== Public Headless CMS & Hosted Forms ====================

    public JsonObject cmsList(String schema, QueryOptions options) {
        Map<String, String> q = options != null ? options.toQueryMap() : Collections.emptyMap();
        return request("GET", "/public/data/" + urlEncode(schema), q, null, AuthMode.API_KEY, null, null, null);
    }

    public JsonObject cmsGet(String schema, String id, String fieldsCsv) {
        Map<String, String> q = (fieldsCsv != null && !fieldsCsv.isEmpty())
                ? Collections.singletonMap("fields", fieldsCsv)
                : Collections.emptyMap();
        return request("GET", "/public/data/" + urlEncode(schema) + "/" + urlEncode(id), q, null, AuthMode.API_KEY, null, null, null);
    }

    public JsonObject getFormConfig(String slug) {
        return request("GET", "/public/forms/" + urlEncode(slug), null, null, AuthMode.NONE, null, null, null);
    }

    public JsonObject submitForm(String slug, Map<String, Object> payload) {
        return request("POST", "/public/forms/" + urlEncode(slug), null, payload, AuthMode.NONE, null, null, 0);
    }

    // ==================== Private Dynamic CRUD Data ====================

    public JsonObject listData(String schema, QueryOptions options) {
        Map<String, String> q = options != null ? options.toQueryMap() : Collections.emptyMap();
        String proj = options != null ? options.getProjectId() : null;
        return request("GET", "/data/" + urlEncode(schema), q, null, AuthMode.JWT, null, proj, null);
    }

    public JsonObject getData(String schema, String id, String overrideProjectId) {
        return request("GET", "/data/" + urlEncode(schema) + "/" + urlEncode(id), null, null, AuthMode.JWT, null, overrideProjectId, null);
    }

    public JsonObject createData(String schema, Map<String, Object> data, String overrideProjectId) {
        return request("POST", "/data/" + urlEncode(schema), null, data, AuthMode.JWT, null, overrideProjectId, null);
    }

    public JsonObject replaceData(String schema, String id, Map<String, Object> data, String overrideProjectId) {
        return request("PUT", "/data/" + urlEncode(schema) + "/" + urlEncode(id), null, data, AuthMode.JWT, null, overrideProjectId, null);
    }

    public JsonObject updateData(String schema, String id, Map<String, Object> patch, String overrideProjectId) {
        return request("PATCH", "/data/" + urlEncode(schema) + "/" + urlEncode(id), null, patch, AuthMode.JWT, null, overrideProjectId, null);
    }

    public JsonObject deleteData(String schema, String id, String overrideProjectId) {
        return request("DELETE", "/data/" + urlEncode(schema) + "/" + urlEncode(id), null, null, AuthMode.JWT, null, overrideProjectId, null);
    }

    public JsonObject bulkImport(String schema, List<Map<String, Object>> items, String overrideProjectId) {
        return request("POST", "/data/" + urlEncode(schema) + "/bulk-import", null, Collections.singletonMap("items", items), AuthMode.JWT, null, overrideProjectId, 0);
    }

    public JsonObject bulkDelete(String schema, List<String> ids, String overrideProjectId) {
        return request("POST", "/data/" + urlEncode(schema) + "/bulk-delete", null, Collections.singletonMap("ids", ids), AuthMode.JWT, null, overrideProjectId, 0);
    }

    // ==================== Projects, Schemas, Keys, Webhooks, Analytics & Plans ====================

    public JsonObject listProjects() {
        return request("GET", "/projects", null, null, AuthMode.JWT, null, null, null);
    }

    public JsonObject createProject(Map<String, Object> payload) {
        return request("POST", "/projects", null, payload, AuthMode.JWT, null, null, 0);
    }

    public JsonObject listSchemas() {
        return request("GET", "/schemas", null, null, AuthMode.JWT, null, null, null);
    }

    public JsonObject listApiKeys() {
        return request("GET", "/api-keys", null, null, AuthMode.JWT, null, null, null);
    }

    public JsonObject listWebhooks() {
        return request("GET", "/webhooks", null, null, AuthMode.JWT, null, null, null);
    }

    public JsonObject analyticsOverview(int days) {
        return request("GET", "/analytics/overview", Collections.singletonMap("days", String.valueOf(days)), null, AuthMode.JWT, null, null, null);
    }

    public JsonObject listPlans() {
        return request("GET", "/plans", null, null, AuthMode.NONE, null, null, null);
    }

    public JsonObject requestPlanUpgrade(Map<String, Object> payload) {
        return request("POST", "/plan-requests", null, payload, AuthMode.JWT, null, null, 0);
    }

    // ==================== Core HTTP Engine ====================

    public enum AuthMode {
        JWT, API_KEY, NONE
    }

    public JsonObject request(
            String method,
            String path,
            Map<String, String> query,
            Object body,
            AuthMode authMode,
            String overrideApiKey,
            String overrideProjectId,
            Integer overrideRetries
    ) {
        String verb = method.toUpperCase(Locale.ROOT);
        Map<String, String> headers = new LinkedHashMap<>();
        headers.put("Accept", "application/json");
        headers.put("User-Agent", "dynamic-api-java/1.0.0");
        headers.putAll(customHeaders);

        String jsonBody = null;
        if (body != null) {
            headers.put("Content-Type", "application/json");
            jsonBody = GSON.toJson(body);
        }

        if (authMode == AuthMode.JWT) {
            if (token == null || token.isEmpty()) {
                throw new DynamicApiException("Missing JWT token. Call login() or setToken() first.", 401);
            }
            headers.put("Authorization", "Bearer " + token);
            String proj = (overrideProjectId != null && !overrideProjectId.isEmpty()) ? overrideProjectId : projectId;
            if (proj != null && !proj.isEmpty()) {
                headers.put("X-Project-Id", proj);
            }
        } else if (authMode == AuthMode.API_KEY) {
            String key = (overrideApiKey != null && !overrideApiKey.isEmpty()) ? overrideApiKey : apiKey;
            if (key == null || key.isEmpty()) {
                throw new DynamicApiException("Missing API Key. Configure apiKey() or pass overrideApiKey.", 401);
            }
            headers.put("X-API-Key", key);
        }

        String qs = (query != null && !query.isEmpty()) ? ("?" + encodeQuery(query)) : "";
        String normPath = path.startsWith("/") ? path : ("/" + path);
        String url = baseUrl + normPath + qs;
        int maxRetries = overrideRetries != null
                ? overrideRetries
                : (("GET".equals(verb) || "POST".equals(verb)) ? retries : 0);

        for (int attempt = 0; attempt <= maxRetries; attempt++) {
            HttpTransport.Response res = transport.send(verb, url, headers, jsonBody);
            int status = res.getStatus();
            String rawBody = res.getBody();

            if (status == 204) {
                JsonObject ok = new JsonObject();
                ok.addProperty("ok", true);
                return ok;
            }

            JsonObject parsed = parseJsonObject(rawBody);
            if (status >= 200 && status < 300) {
                return parsed;
            }

            Integer retryAfter = extractRetryAfter(res.getHeaders(), parsed);
            boolean retryable = (status == 429 || status == 502 || status == 503 || status == 504);
            if (retryable && attempt < maxRetries) {
                long waitMs = (retryAfter != null && retryAfter > 0 && retryAfter <= 10)
                        ? retryAfter * 1000L
                        : retryDelayMs * (1L << attempt);
                sleepQuietly(waitMs);
                continue;
            }

            String errMsg = (parsed.has("error") && parsed.get("error").isJsonPrimitive())
                    ? parsed.get("error").getAsString()
                    : ("HTTP " + status);
            throw new DynamicApiException(errMsg, status, parsed, retryAfter);
        }

        throw new DynamicApiException("Request failed after retries", 0);
    }

    private static HttpTransport.Response executeJdkHttp(
            HttpClient client,
            String method,
            String url,
            Map<String, String> headers,
            String body,
            Duration timeout
    ) {
        HttpRequest.Builder reqBuilder = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(timeout);

        for (Map.Entry<String, String> entry : headers.entrySet()) {
            reqBuilder.header(entry.getKey(), entry.getValue());
        }

        HttpRequest.BodyPublisher publisher = body != null
                ? HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8)
                : HttpRequest.BodyPublishers.noBody();
        reqBuilder.method(method, publisher);

        try {
            HttpResponse<String> resp = client.send(reqBuilder.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            Map<String, String> flatHeaders = new HashMap<>();
            resp.headers().map().forEach((k, v) -> {
                if (v != null && !v.isEmpty()) {
                    flatHeaders.put(k.toLowerCase(Locale.ROOT), v.get(0));
                }
            });
            return new HttpTransport.Response(resp.statusCode(), flatHeaders, resp.body());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new DynamicApiException("Request interrupted", 0, new JsonObject(), null, e);
        } catch (IOException e) {
            throw new DynamicApiException("Network error: " + e.getMessage(), 0, new JsonObject(), null, e);
        }
    }

    private static JsonObject parseJsonObject(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            return new JsonObject();
        }
        try {
            JsonElement el = JsonParser.parseString(raw);
            if (el.isJsonObject()) {
                return el.getAsJsonObject();
            }
            JsonObject wrapper = new JsonObject();
            wrapper.add("data", el);
            return wrapper;
        } catch (Exception e) {
            JsonObject wrapper = new JsonObject();
            wrapper.addProperty("raw", raw);
            return wrapper;
        }
    }

    private static Integer extractRetryAfter(Map<String, String> headers, JsonObject body) {
        if (headers != null) {
            for (Map.Entry<String, String> entry : headers.entrySet()) {
                if ("retry-after".equalsIgnoreCase(entry.getKey())) {
                    try {
                        return Integer.parseInt(entry.getValue().trim());
                    } catch (NumberFormatException ignored) {
                    }
                }
            }
        }
        if (body != null && body.has("retry_after") && body.get("retry_after").isJsonPrimitive()) {
            try {
                return body.get("retry_after").getAsInt();
            } catch (Exception ignored) {
            }
        }
        return null;
    }

    private static void sleepQuietly(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private static String urlEncode(String s) {
        return URLEncoder.encode(s, StandardCharsets.UTF_8);
    }

    private static String encodeQuery(Map<String, String> query) {
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, String> entry : query.entrySet()) {
            if (sb.length() > 0) sb.append('&');
            sb.append(urlEncode(entry.getKey())).append('=').append(urlEncode(entry.getValue()));
        }
        return sb.toString();
    }
}
