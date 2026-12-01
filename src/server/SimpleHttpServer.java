package server;

import server.util.HttpUtils;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Minimal HTTP/1.1 server suitable for this educational project. */
public class SimpleHttpServer implements AutoCloseable {
    private static final int MAX_HEADER_BYTES = 16 * 1024;
    private static final int MAX_BODY_BYTES = 1024 * 1024;
    private final int port;
    private final Router router;
    private final ExecutorService workers = Executors.newFixedThreadPool(Math.max(4, Runtime.getRuntime().availableProcessors()));
    private volatile boolean running;
    private ServerSocket serverSocket;

    public SimpleHttpServer(int port, Router router) {
        this.port = port;
        this.router = router;
    }

    public void start() throws IOException {
        serverSocket = new ServerSocket(port);
        running = true;
        System.out.println("Форум запущен: http://localhost:" + port);
        while (running) {
            try {
                Socket client = serverSocket.accept();
                workers.submit(() -> process(client));
            } catch (IOException e) {
                if (running) System.err.println("Ошибка принятия подключения: " + e.getMessage());
            }
        }
    }

    private void process(Socket socket) {
        try (socket; InputStream input = socket.getInputStream(); OutputStream output = socket.getOutputStream()) {
            socket.setSoTimeout(10000);
            HttpRequest request = readRequest(input);
            router.handle(request, output);
        } catch (PayloadTooLargeException e) {
            try (OutputStream out = socket.getOutputStream()) { HttpUtils.sendText(out, 413, "Слишком большой запрос", "Максимальный размер тела запроса — 1 МБ."); }
            catch (IOException ignored) { }
        } catch (Exception e) {
            System.err.println("Ошибка обработки запроса: " + e.getMessage());
            try (OutputStream out = socket.getOutputStream()) { HttpUtils.sendText(out, 500, "Ошибка сервера", "Внутренняя ошибка сервера."); }
            catch (IOException ignored) { }
        }
    }

    private HttpRequest readRequest(InputStream input) throws IOException {
        ByteArrayOutputStream headerBuffer = new ByteArrayOutputStream();
        int state = 0;
        while (headerBuffer.size() < MAX_HEADER_BYTES) {
            int value = input.read();
            if (value == -1) throw new IOException("Соединение закрыто до получения заголовков");
            headerBuffer.write(value);
            if ((state == 0 || state == 2) && value == '\r') state++;
            else if ((state == 1 || state == 3) && value == '\n') {
                state++;
                if (state == 4) break;
            } else state = value == '\r' ? 1 : 0;
        }
        if (state != 4) throw new IOException("Слишком длинные или некорректные HTTP-заголовки");

        String headerText = headerBuffer.toString(StandardCharsets.ISO_8859_1);
        String[] lines = headerText.split("\\r\\n");
        if (lines.length == 0) throw new IOException("Пустой HTTP-запрос");
        String[] requestLine = lines[0].split(" ");
        if (requestLine.length < 2) throw new IOException("Некорректная строка запроса");
        String method = requestLine[0];
        String target = requestLine[1];
        String path = target.split("\\?", 2)[0];
        if (path.isEmpty()) path = "/";
        Map<String, String> headers = new LinkedHashMap<>();
        for (int i = 1; i < lines.length; i++) {
            int colon = lines[i].indexOf(':');
            if (colon > 0) headers.put(lines[i].substring(0, colon).trim(), lines[i].substring(colon + 1).trim());
        }
        int contentLength = 0;
        String lengthHeader = headers.entrySet().stream()
            .filter(entry -> entry.getKey().equalsIgnoreCase("Content-Length"))
            .map(Map.Entry::getValue).findFirst().orElse(null);
        if (lengthHeader != null) {
            try { contentLength = Integer.parseInt(lengthHeader); }
            catch (NumberFormatException e) { throw new IOException("Некорректный Content-Length"); }
        }
        if (contentLength < 0) throw new IOException("Некорректный Content-Length");
        if (contentLength > MAX_BODY_BYTES) throw new PayloadTooLargeException();
        byte[] bodyBytes = input.readNBytes(contentLength);
        if (bodyBytes.length != contentLength) throw new IOException("Тело запроса получено не полностью");
        return new HttpRequest(method, target, headers, new String(bodyBytes, StandardCharsets.UTF_8));
    }

    @Override
    public void close() throws IOException {
        running = false;
        if (serverSocket != null) serverSocket.close();
        workers.shutdown();
    }

    private static class PayloadTooLargeException extends IOException {
        private static final long serialVersionUID = 1L;
    }
}
