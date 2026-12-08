package io.github.sinhsac.dynamicapi;

import com.google.gson.JsonObject;
import java.util.List;
import java.util.Map;

/**
 * Fluent collection helper for Dynamic CRUD operations on a specific schema.
 */
public class CollectionClient {
    private final DynamicApiClient client;
    private final String schema;

    public CollectionClient(DynamicApiClient client, String schema) {
        this.client = client;
        this.schema = schema;
    }

    public String getSchema() {
        return schema;
    }

    public JsonObject list() {
        return client.listData(schema, QueryOptions.create());
    }

    public JsonObject list(QueryOptions options) {
        return client.listData(schema, options);
    }

    public JsonObject get(String id) {
        return client.getData(schema, id, null);
    }

    public JsonObject get(String id, String projectId) {
        return client.getData(schema, id, projectId);
    }

    public JsonObject create(Map<String, Object> data) {
        return client.createData(schema, data, null);
    }

    public JsonObject create(Map<String, Object> data, String projectId) {
        return client.createData(schema, data, projectId);
    }

    public JsonObject replace(String id, Map<String, Object> data) {
        return client.replaceData(schema, id, data, null);
    }

    public JsonObject update(String id, Map<String, Object> patch) {
        return client.updateData(schema, id, patch, null);
    }

    public JsonObject delete(String id) {
        return client.deleteData(schema, id, null);
    }

    public JsonObject bulkImport(List<Map<String, Object>> items) {
        return client.bulkImport(schema, items, null);
    }

    public JsonObject bulkDelete(List<String> ids) {
        return client.bulkDelete(schema, ids, null);
    }
}
