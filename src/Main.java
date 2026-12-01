import forum.handlers.AdminHandler;
import forum.handlers.BoardHandler;
import forum.handlers.PostHandler;
import forum.handlers.ThreadHandler;
import forum.service.BoardService;
import forum.service.PostService;
import forum.service.TopicService;
import forum.storage.FileStorage;
import server.Router;
import server.SimpleHttpServer;
import server.StaticFileHandler;
import server.util.HttpUtils;
import java.nio.file.Path;

public class Main {
    public static void main(String[] args) throws Exception {
        int port = args.length > 0 ? Integer.parseInt(args[0]) : 8080;
        Path dataDirectory = Path.of(System.getenv().getOrDefault("FORUM_DATA_DIR", "data"));
        Path staticDirectory = Path.of(System.getenv().getOrDefault("FORUM_STATIC_DIR", "static"));

        FileStorage storage = new FileStorage(dataDirectory);
        BoardService boardService = new BoardService(storage);
        TopicService topicService = new TopicService(storage);
        PostService postService = new PostService(storage);

        Router router = new Router();
        new BoardHandler(boardService, topicService).register(router);
        new ThreadHandler(topicService, postService, boardService).register(router);
        new PostHandler(topicService, postService).register(router);
        new AdminHandler().register(router);
        router.notFound(new StaticFileHandler(staticDirectory));

        try (SimpleHttpServer server = new SimpleHttpServer(port, router)) {
            server.start();
        }
    }
}
