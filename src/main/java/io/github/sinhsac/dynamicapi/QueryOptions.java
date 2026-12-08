package io.github.sinhsac.dynamicapi;

import com.google.gson.Gson;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Fluent query options builder for listData() and cmsList().
 */
public class QueryOptions {
    private static final Gson GSON = new Gson();

    private String q;
    private String from;
    private String to;
    private String range;
    private String fields;
    private Map<String, Object> filter;
    private Integer limit;
    private Integer skip;
    private String order;
    private String projectId;

    public static QueryOptions create() {
        return new QueryOptions();
    }

    public QueryOptions q(String q) {
        this.q = q;
        return this;
    }

    public QueryOptions from(String from) {
        this.from = from;
        return this;
    }

    public QueryOptions to(String to) {
        this.to = to;
        return this;
    }

    public QueryOptions range(String range) {
        this.range = range;
        return this;
    }

    public QueryOptions fields(List<String> fields) {
        this.fields = fields != null ? String.join(",", fields) : null;
        return this;
    }

    public QueryOptions fields(String fieldsCsv) {
        this.fields = fieldsCsv;
        return this;
    }

    public QueryOptions filter(Map<String, Object> filter) {
        this.filter = filter;
        return this;
    }

    public QueryOptions limit(int limit) {
        this.limit = limit;
        return this;
    }

    public QueryOptions skip(int skip) {
        this.skip = skip;
        return this;
    }

    public QueryOptions order(String order) {
        this.order = order;
        return this;
    }

    public QueryOptions projectId(String projectId) {
        this.projectId = projectId;
        return this;
    }

    public String getProjectId() {
        return projectId;
    }

    Map<String, String> toQueryMap() {
        Map<String, String> map = new LinkedHashMap<>();
        if (q != null && !q.isEmpty()) map.put("q", q);
        if (from != null && !from.isEmpty()) map.put("from", from);
        if (to != null && !to.isEmpty()) map.put("to", to);
        if (range != null && !range.isEmpty()) map.put("range", range);
        if (fields != null && !fields.isEmpty()) map.put("fields", fields);
        if (filter != null && !filter.isEmpty()) map.put("filter", GSON.toJson(filter));
        if (limit != null) map.put("limit", String.valueOf(limit));
        if (skip != null) map.put("skip", String.valueOf(skip));
        if (order != null && !order.isEmpty()) map.put("order", order);
        return map;
    }
}
