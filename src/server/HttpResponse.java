package server;

import server.util.HttpUtils;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

/** Small response helper for handlers that prefer building a response object. */
public class HttpResponse {
    private final int status;
    private final String contentType;
    private final String body;
    private final Map<String, String> headers = new LinkedHashMap<>();

    public HttpResponse(int status, String contentType, String body) {
        this.status = status;
        this.contentType = contentType;
        this.body = body == null ? "" : body;
    }

    public HttpResponse header(String name, String value) { headers.put(name, value); return this; }
    public void send(OutputStream output) throws IOException {
        HttpUtils.sendResponse(output, status, contentType, body.getBytes(StandardCharsets.UTF_8), headers);
    }
}
