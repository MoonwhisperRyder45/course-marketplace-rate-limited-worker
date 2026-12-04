package dev.learningmarket.infrai;

import java.util.Map;

public final class InfraiException extends RuntimeException {
    private final int status;
    private final Map<String, Object> error;

    public InfraiException(int status, Map<String, Object> error) {
        super(String.valueOf(error.getOrDefault("message", error.getOrDefault("code", "Request rejected"))));
        this.status = status;
        this.error = Map.copyOf(error);
    }

    public int status() { return status; }
    public Map<String, Object> error() { return error; }
}
