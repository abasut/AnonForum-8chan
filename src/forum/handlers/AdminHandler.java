package forum.handlers;

import server.HttpRequest;
import server.Router;
import server.util.HttpUtils;
import java.io.IOException;
import java.io.OutputStream;

/** Minimal diagnostic endpoint; no privileged actions or authentication are exposed. */
public class AdminHandler {
    public void register(Router router) { router.get("/admin/health", this::health); }
    private void health(HttpRequest request, OutputStream out) throws IOException {
        HttpUtils.sendResponse(out, 200, "application/json; charset=utf-8",
            "{\"status\":\"ok\",\"application\":\"8chan\"}".getBytes(java.nio.charset.StandardCharsets.UTF_8), java.util.Map.of());
    }
}
