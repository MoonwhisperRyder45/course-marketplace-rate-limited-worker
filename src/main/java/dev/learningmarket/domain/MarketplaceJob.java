package dev.learningmarket.domain;

import java.util.Map;

public record MarketplaceJob(
        String orderId, String courseId, boolean sellerAssetsReady, boolean buyerUpdateAccepted) {

    public static MarketplaceJob fromPayload(Map<String, Object> payload) {
        return new MarketplaceJob(
                required(payload, "order_id"),
                required(payload, "course_id"),
                Boolean.TRUE.equals(payload.get("seller_assets_ready")),
                Boolean.TRUE.equals(payload.get("buyer_update_accepted")));
    }

    private static String required(Map<String, Object> payload, String key) {
        Object value = payload.get(key);
        if (!(value instanceof String text) || text.isBlank()) {
            throw new IllegalArgumentException(key + " is required");
        }
        return text;
    }
}
