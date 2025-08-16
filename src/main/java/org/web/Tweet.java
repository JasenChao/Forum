package org.web;

import org.json.JSONObject;

import java.time.Instant;

public record Tweet(
        String username,
        String message,
        Instant createdAt
) {
    public JSONObject toJson() {
        return new JSONObject()
                .put("username", username)
                .put("message", message)
                .put("createdAt", createdAt.toString());
    }
}
