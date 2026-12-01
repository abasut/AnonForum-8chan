package server;

import server.util.HttpUtils;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

public class HttpRequest {
    private final String method;
    private final String path;
    private final Map<String, String> headers;
    private final String body;
    private final Map<String, String> formParams;
    private final Map<String, String> queryParams;
    private Map<String, String> pathParams = new LinkedHashMap<>();

    public HttpRequest(String method, String path, Map<String, String> headers, String body) {
        this.method = method.toUpperCase(Locale.ROOT);
        this.path = path == null ? "/" : path.split("\\?", 2)[0];
        Map<String, String> normalizedHeaders = new LinkedHashMap<>();
        headers.forEach((k, v) -> normalizedHeaders.put(k.toLowerCase(Locale.ROOT), v));
        this.headers = Collections.unmodifiableMap(normalizedHeaders);
        this.body = body == null ? "" : body;
        this.formParams = HttpUtils.parseForm(this.body);
        this.queryParams = HttpUtils.parseQuery(path);
    }

    public String getMethod() { return method; }
    public String getPath() { return path; }
    public Map<String, String> getHeaders() { return headers; }
    public String getHeader(String name) { return headers.get(name.toLowerCase(Locale.ROOT)); }
    public String getBody() { return body; }
    public Map<String, String> getFormParams() { return formParams; }
    public Map<String, String> getQueryParams() { return queryParams; }
    public Map<String, String> getPathParams() { return Collections.unmodifiableMap(pathParams); }
    public String getPathParam(String name) { return pathParams.get(name); }
    public String getFormParam(String name) { return formParams.get(name); }
    public String getQueryParam(String name) { return queryParams.get(name); }

    void setPathParams(Map<String, String> params) { this.pathParams = new LinkedHashMap<>(params); }
}
