package io.github.sinhsac.dynamicapi;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class DynamicApiClientTest {
    private static final Gson GSON = new Gson();

    @Test
    void loginStoresTokenAndCollectionSendsBearerAndProjectHeader() {
        List<String> urls = new ArrayList<>();
        List<Map<String, String>> capturedHeaders = new ArrayList<>();

        DynamicApiClient client = DynamicApiClient.builder("https://hotrogiaiphapso.info/")
                .projectId("shop")
                .transport((method, url, headers, body) -> {
                    urls.add(url);
                    capturedHeaders.add(headers);
                    if (url.endsWith("/login")) {
                        return new HttpTransport.Response(200, Collections.emptyMap(),
                                "{\"token\":\"jwt_java_123\",\"user\":{\"username\":\"alice\"}}");
                    }
                    if (url.contains("/data/orders")) {
                        return new HttpTransport.Response(200, Collections.emptyMap(),
                                "{\"data\":[{\"id\":\"o1\"}],\"total\":1}");
                    }
                    return new HttpTransport.Response(404, Collections.emptyMap(), "{\"error\":\"Not found\"}");
                })
                .build();

        JsonObject login = client.login("alice", "Secret123");
        assertEquals("jwt_java_123", login.get("token").getAsString());
        assertEquals("jwt_java_123", client.getToken());

        CollectionClient orders = client.collection("orders");
        JsonObject listed = orders.list(QueryOptions.create().q("alex").fields(List.of("customer", "amount")).limit(10));
        assertEquals(1, listed.get("total").getAsInt());

        assertEquals("Bearer jwt_java_123", capturedHeaders.get(1).get("Authorization"));
        assertEquals("shop", capturedHeaders.get(1).get("X-Project-Id"));
        assertTrue(urls.get(1).contains("q=alex"));
    }

    @Test
    void publicTrackBatchChunkingCmsAndPixelUrl() {
        AtomicInteger callCount = new AtomicInteger(0);
        List<Map<String, String>> capturedHeaders = new ArrayList<>();

        DynamicApiClient client = DynamicApiClient.builder("https://hotrogiaiphapso.info")
                .apiKey("ak_java_key")
                .transport((method, url, headers, body) -> {
                    callCount.incrementAndGet();
                    capturedHeaders.add(headers);
                    if (url.endsWith("/public/collect")) {
                        return new HttpTransport.Response(201, Collections.emptyMap(), "{\"ok\":true,\"id\":\"ev1\"}");
                    }
                    if (url.endsWith("/public/batch")) {
                        JsonObject req = GSON.fromJson(body, JsonObject.class);
                        int sz = req.getAsJsonArray("events").size();
                        return new HttpTransport.Response(201, Collections.emptyMap(), "{\"ok\":true,\"inserted\":" + sz + "}");
                    }
                    if (url.contains("/public/data/posts")) {
                        return new HttpTransport.Response(200, Collections.emptyMap(),
                                "{\"data\":[{\"id\":\"p1\",\"data\":{\"title\":\"Hello\"}}],\"total\":1}");
                    }
                    return new HttpTransport.Response(404, Collections.emptyMap(), "{}");
                })
                .build();

        JsonObject track = client.track("pageviews", Map.of("path", "/home"));
        assertTrue(track.get("ok").getAsBoolean());
        assertEquals("ak_java_key", capturedHeaders.get(0).get("X-API-Key"));

        List<Map<String, Object>> events = new ArrayList<>();
        for (int i = 0; i < 62; i++) {
            Map<String, Object> ev = new LinkedHashMap<>();
            ev.put("schema", "clicks");
            ev.put("data", Map.of("i", i));
            events.add(ev);
        }
        JsonObject batch = client.batch(events);
        assertEquals(62, batch.get("inserted").getAsInt());
        assertEquals(3, callCount.get());

        JsonObject cms = client.cmsList("posts", QueryOptions.create().fields("title"));
        assertEquals("Hello", cms.getAsJsonArray("data").get(0).getAsJsonObject().getAsJsonObject("data").get("title").getAsString());

        String px = client.pixelUrl("pageviews", "https://demo.test", "Home");
        assertTrue(px.contains("/public/pixel.gif?"));
        assertTrue(px.contains("api_key=ak_java_key"));
    }

    @Test
    void retriesTransient503AndThrowsTyped401Exception() {
        AtomicInteger attempts = new AtomicInteger(0);
        DynamicApiClient client = DynamicApiClient.builder("https://hotrogiaiphapso.info")
                .token("expired")
                .retries(2)
                .retryDelayMs(50)
                .transport((method, url, headers, body) -> {
                    int n = attempts.incrementAndGet();
                    if (url.endsWith("/health") && n == 1) {
                        return new HttpTransport.Response(503, Collections.emptyMap(), "{\"error\":\"Temporary outage\"}");
                    }
                    if (url.endsWith("/health")) {
                        return new HttpTransport.Response(200, Collections.emptyMap(), "{\"status\":\"ok\"}");
                    }
                    return new HttpTransport.Response(401, Collections.emptyMap(), "{\"error\":\"Invalid token\"}");
                })
                .build();

        JsonObject h = client.health();
        assertEquals("ok", h.get("status").getAsString());
        assertEquals(2, attempts.get());

        DynamicApiException ex = assertThrows(DynamicApiException.class, client::me);
        assertTrue(ex.isUnauthorized());
        assertEquals(401, ex.getStatusCode());
    }
}
