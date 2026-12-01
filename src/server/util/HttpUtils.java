package server.util;

import java.io.IOException;
import java.io.OutputStream;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

public final class HttpUtils {
    private HttpUtils() { }

    public static void sendResponse(OutputStream out, int status, String contentType, byte[] body, Map<String, String> extraHeaders) throws IOException {
        String reason = reasonPhrase(status);
        StringBuilder headers = new StringBuilder();
        headers.append("HTTP/1.1 ").append(status).append(' ').append(reason).append("\r\n");
        headers.append("Content-Type: ").append(contentType).append("\r\n");
        headers.append("Content-Length: ").append(body.length).append("\r\n");
        headers.append("Connection: close\r\n");
        headers.append("X-Content-Type-Options: nosniff\r\n");
        headers.append("X-Frame-Options: DENY\r\n");
        headers.append("Referrer-Policy: no-referrer\r\n");
        if (extraHeaders != null) extraHeaders.forEach((k, v) -> headers.append(k).append(": ").append(v).append("\r\n"));
        headers.append("\r\n");
        out.write(headers.toString().getBytes(StandardCharsets.ISO_8859_1));
        out.write(body);
        out.flush();
    }

    public static void sendHtml(OutputStream out, int status, String html) throws IOException {
        sendResponse(out, status, "text/html; charset=utf-8", html.getBytes(StandardCharsets.UTF_8), Map.of());
    }
    public static void sendText(OutputStream out, int status, String title, String message) throws IOException {
        String html = "<!doctype html><html lang=\"ru\"><meta charset=\"utf-8\"><title>" + escapeHtml(title) +
            "</title><body><h1>" + escapeHtml(title) + "</h1><p>" + escapeHtml(message) + "</p><p><a href=\"/\">На главную</a></p></body></html>";
        sendHtml(out, status, html);
    }
    public static void redirect(OutputStream out, String location) throws IOException {
        Map<String, String> headers = new LinkedHashMap<>();
        headers.put("Location", location);
        sendResponse(out, 303, "text/plain; charset=utf-8", new byte[0], headers);
    }
    public static void sendBytes(OutputStream out, int status, String contentType, byte[] bytes) throws IOException {
        sendResponse(out, status, contentType, bytes, Map.of());
    }

    public static String escapeHtml(String value) {
        if (value == null) return "";
        StringBuilder out = new StringBuilder(value.length() + 16);
        for (char c : value.toCharArray()) {
            switch (c) {
                case '&' -> out.append("&amp;");
                case '<' -> out.append("&lt;");
                case '>' -> out.append("&gt;");
                case '"' -> out.append("&quot;");
                case '\'' -> out.append("&#x27;");
                default -> out.append(c);
            }
        }
        return out.toString();
    }

    public static String urlDecode(String value) {
        try { return URLDecoder.decode(value, StandardCharsets.UTF_8); }
        catch (IllegalArgumentException e) { return value; }
    }

    public static Map<String, String> parseForm(String encoded) { return parsePairs(encoded); }
    public static Map<String, String> parseQuery(String target) {
        if (target == null) return Map.of();
        int q = target.indexOf('?');
        return q < 0 || q == target.length() - 1 ? Map.of() : parsePairs(target.substring(q + 1));
    }
    private static Map<String, String> parsePairs(String encoded) {
        Map<String, String> values = new LinkedHashMap<>();
        if (encoded == null || encoded.isBlank()) return values;
        for (String pair : encoded.split("&")) {
            if (pair.isEmpty()) continue;
            int equals = pair.indexOf('=');
            String key = equals < 0 ? pair : pair.substring(0, equals);
            String value = equals < 0 ? "" : pair.substring(equals + 1);
            values.put(urlDecode(key), urlDecode(value));
        }
        return values;
    }

    private static String reasonPhrase(int status) {
        return switch (status) {
            case 200 -> "OK";
            case 201 -> "Created";
            case 303 -> "See Other";
            case 400 -> "Bad Request";
            case 404 -> "Not Found";
            case 405 -> "Method Not Allowed";
            case 413 -> "Payload Too Large";
            case 500 -> "Internal Server Error";
            default -> "OK";
        };
    }
}
