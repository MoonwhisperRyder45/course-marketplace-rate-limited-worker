package dev.learningmarket.domain;

import java.util.Map;

public record OrderHandoff(String orderId, String courseId, String state) {
    public Map<String, Object> payload() {
        return Map.of("order_id", orderId, "course_id", courseId, "state", state);
    }
}
