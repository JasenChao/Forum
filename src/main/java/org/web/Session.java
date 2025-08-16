package org.web;

import org.json.JSONObject;

import java.time.Instant;

public record Session(
        String username,
        String cookie,
        String hash,
        Instant expiredAt
) {
    public JSONObject toJSON() {
        return new JSONObject()
                .put("username", username)
                .put("hash", hash)
                .put("expiredAt", expiredAt.toString());
    }
}
