package server;

import server.util.HttpUtils;
import java.io.IOException;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class Router {
    private record Route(String method, String[] segments, RouteHandler handler) { }
    private final List<Route> routes = new ArrayList<>();
    private RouteHandler notFoundHandler;

    public Router get(String path, RouteHandler handler) { return add("GET", path, handler); }
    public Router post(String path, RouteHandler handler) { return add("POST", path, handler); }
    public Router add(String method, String path, RouteHandler handler) {
        routes.add(new Route(method.toUpperCase(), splitPath(path), handler));
        return this;
    }
    public Router notFound(RouteHandler handler) { this.notFoundHandler = handler; return this; }

    public void handle(HttpRequest request, OutputStream output) throws IOException {
        String[] actual = splitPath(request.getPath());
        for (Route route : routes) {
            if (!route.method.equals(request.getMethod()) || route.segments.length != actual.length) continue;
            Map<String, String> params = new LinkedHashMap<>();
            boolean matches = true;
            for (int i = 0; i < actual.length; i++) {
                String expected = route.segments[i];
                if (expected.startsWith("{") && expected.endsWith("}")) {
                    params.put(expected.substring(1, expected.length() - 1), HttpUtils.urlDecode(actual[i]));
                } else if (!expected.equals(actual[i])) { matches = false; break; }
            }
            if (matches) {
                request.setPathParams(params);
                route.handler.handle(request, output);
                return;
            }
        }
        if (notFoundHandler != null) notFoundHandler.handle(request, output);
        else HttpUtils.sendText(output, 404, "Not Found", "Маршрут не найден");
    }

    private String[] splitPath(String path) {
        String clean = path == null ? "/" : path.split("\\?", 2)[0];
        if (clean.isEmpty() || clean.equals("/")) return new String[0];
        String normalized = clean.startsWith("/") ? clean.substring(1) : clean;
        if (normalized.endsWith("/")) normalized = normalized.substring(0, normalized.length() - 1);
        return normalized.isEmpty() ? new String[0] : normalized.split("/");
    }
}
