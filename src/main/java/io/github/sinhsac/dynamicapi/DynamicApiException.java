package io.github.sinhsac.dynamicapi;

import com.google.gson.JsonObject;

/**
 * Typed runtime exception thrown by DynamicApiClient on HTTP or network errors.
 */
public class DynamicApiException extends RuntimeException {
    private final int statusCode;
    private final JsonObject details;
    private final Integer retryAfter;

    public DynamicApiException(String message, int statusCode) {
        this(message, statusCode, new JsonObject(), null, null);
    }

    public DynamicApiException(String message, int statusCode, JsonObject details, Integer retryAfter) {
        this(message, statusCode, details, retryAfter, null);
    }

    public DynamicApiException(String message, int statusCode, JsonObject details, Integer retryAfter, Throwable cause) {
        super(message, cause);
        this.statusCode = statusCode;
        this.details = details != null ? details : new JsonObject();
        this.retryAfter = retryAfter;
    }

    public int getStatusCode() {
        return statusCode;
    }

    public JsonObject getDetails() {
        return details;
    }

    public Integer getRetryAfter() {
        return retryAfter;
    }

    public boolean isUnauthorized() {
        return statusCode == 401;
    }

    public boolean isForbidden() {
        return statusCode == 403;
    }

    public boolean isNotFound() {
        return statusCode == 404;
    }

    public boolean isValidationError() {
        return statusCode == 400 || statusCode == 422;
    }

    public boolean isRateLimited() {
        return statusCode == 429;
    }
}
