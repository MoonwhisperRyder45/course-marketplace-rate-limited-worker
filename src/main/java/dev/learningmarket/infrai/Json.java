package dev.learningmarket.infrai;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class Json {
    private Json() {}

    public static Object parse(String text) {
        Parser parser = new Parser(text);
        Object value = parser.value();
        parser.space();
        if (!parser.done()) throw new IllegalArgumentException("Unexpected JSON content");
        return value;
    }

    public static String write(Object value) {
        if (value == null) return "null";
        if (value instanceof String s) return '"' + escape(s) + '"';
        if (value instanceof Number || value instanceof Boolean) return value.toString();
        if (value instanceof Map<?, ?> map) {
            List<String> parts = new ArrayList<>();
            map.forEach((key, item) -> parts.add(write(String.valueOf(key)) + ":" + write(item)));
            return "{" + String.join(",", parts) + "}";
        }
        if (value instanceof Iterable<?> items) {
            List<String> parts = new ArrayList<>();
            items.forEach(item -> parts.add(write(item)));
            return "[" + String.join(",", parts) + "]";
        }
        throw new IllegalArgumentException("Unsupported JSON value: " + value.getClass());
    }

    private static String escape(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"")
                .replace("\n", "\\n").replace("\r", "\\r").replace("\t", "\\t");
    }

    private static final class Parser {
        private final String text;
        private int at;
        private Parser(String text) { this.text = text; }
        private boolean done() { return at == text.length(); }
        private void space() { while (!done() && Character.isWhitespace(text.charAt(at))) at++; }
        private Object value() {
            space();
            if (done()) throw new IllegalArgumentException("Expected JSON value");
            return switch (text.charAt(at)) {
                case '{' -> object(); case '[' -> array(); case '"' -> string();
                case 't' -> literal("true", true); case 'f' -> literal("false", false);
                case 'n' -> literal("null", null); default -> number();
            };
        }
        private Map<String, Object> object() {
            at++;
            Map<String, Object> result = new LinkedHashMap<>();
            space();
            if (take('}')) return result;
            do {
                space();
                String key = string();
                space();
                expect(':');
                result.put(key, value());
                space();
            } while (take(','));
            expect('}');
            return result;
        }
        private List<Object> array() {
            at++;
            List<Object> result = new ArrayList<>();
            space();
            if (take(']')) return result;
            do { result.add(value()); space(); } while (take(','));
            expect(']');
            return result;
        }
        private String string() {
            expect('"');
            StringBuilder result = new StringBuilder();
            while (!done()) {
                char c = text.charAt(at++);
                if (c == '"') return result.toString();
                if (c != '\\') { result.append(c); continue; }
                if (done()) throw new IllegalArgumentException("Bad JSON escape");
                char escaped = text.charAt(at++);
                result.append(switch (escaped) {
                    case '"', '\\', '/' -> escaped; case 'b' -> '\b'; case 'f' -> '\f';
                    case 'n' -> '\n'; case 'r' -> '\r'; case 't' -> '\t';
                    case 'u' -> (char) Integer.parseInt(read(4), 16);
                    default -> throw new IllegalArgumentException("Bad JSON escape");
                });
            }
            throw new IllegalArgumentException("Unterminated JSON string");
        }
        private Object number() {
            int start = at;
            while (!done() && "-+0123456789.eE".indexOf(text.charAt(at)) >= 0) at++;
            String token = text.substring(start, at);
            try { return token.contains(".") || token.contains("e") || token.contains("E")
                    ? Double.parseDouble(token) : Long.parseLong(token); }
            catch (NumberFormatException e) { throw new IllegalArgumentException("Bad JSON number", e); }
        }
        private Object literal(String token, Object value) {
            if (!read(token.length()).equals(token)) throw new IllegalArgumentException("Bad JSON literal");
            return value;
        }
        private String read(int count) {
            if (at + count > text.length()) throw new IllegalArgumentException("Unexpected end of JSON");
            String value = text.substring(at, at + count); at += count; return value;
        }
        private boolean take(char expected) {
            if (!done() && text.charAt(at) == expected) { at++; return true; }
            return false;
        }
        private void expect(char expected) {
            if (!take(expected)) throw new IllegalArgumentException("Expected " + expected);
        }
    }
}
