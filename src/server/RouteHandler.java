package server;

import java.io.IOException;
import java.io.OutputStream;

@FunctionalInterface
public interface RouteHandler {
    void handle(HttpRequest request, OutputStream output) throws IOException;
}
