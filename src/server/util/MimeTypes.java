package server.util;

import java.util.Map;
import java.util.Locale;

public final class MimeTypes {
    private static final Map<String, String> TYPES = Map.ofEntries(
        Map.entry(".html", "text/html; charset=utf-8"),
        Map.entry(".css", "text/css; charset=utf-8"),
        Map.entry(".js", "application/javascript; charset=utf-8"),
        Map.entry(".png", "image/png"),
        Map.entry(".jpg", "image/jpeg"),
        Map.entry(".jpeg", "image/jpeg"),
        Map.entry(".gif", "image/gif"),
        Map.entry(".svg", "image/svg+xml"),
        Map.entry(".ico", "image/x-icon"),
        Map.entry(".txt", "text/plain; charset=utf-8")
    );
    private MimeTypes() { }
    public static String forFile(String filename) {
        String lower = filename.toLowerCase(Locale.ROOT);
        int dot = lower.lastIndexOf('.');
        return dot < 0 ? "application/octet-stream" : TYPES.getOrDefault(lower.substring(dot), "application/octet-stream");
    }
}
