package server;

import server.util.HttpUtils;
import server.util.MimeTypes;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;

public class StaticFileHandler implements RouteHandler {
    private final Path staticRoot;
    public StaticFileHandler(Path staticRoot) { this.staticRoot = staticRoot.toAbsolutePath().normalize(); }

    @Override
    public void handle(HttpRequest request, OutputStream output) throws IOException {
        String path = request.getPath();
        if (!path.startsWith("/static/")) {
            HttpUtils.sendText(output, 404, "Страница не найдена", "Запрошенный адрес не существует.");
            return;
        }
        String relative = HttpUtils.urlDecode(path.substring("/static/".length()));
        Path file = staticRoot.resolve(relative).normalize();
        if (!file.startsWith(staticRoot) || !Files.isRegularFile(file)) {
            HttpUtils.sendText(output, 404, "Файл не найден", "Статический файл не найден.");
            return;
        }
        HttpUtils.sendBytes(output, 200, MimeTypes.forFile(file.getFileName().toString()), Files.readAllBytes(file));
    }
}
