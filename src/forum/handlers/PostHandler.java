package forum.handlers;

import forum.model.Topic;
import forum.service.PostService;
import forum.service.TopicService;
import server.HttpRequest;
import server.Router;
import server.util.HttpUtils;
import java.io.IOException;
import java.io.OutputStream;

public class PostHandler {
    private final TopicService topics;
    private final PostService posts;
    public PostHandler(TopicService topics, PostService posts) { this.topics = topics; this.posts = posts; }

    public void register(Router router) {
        router.post("/thread/{topicId}/reply", this::reply);
        router.post("/thread/{topicId}/post/{postId}/delete", this::deletePost);
    }

    private void reply(HttpRequest request, OutputStream out) throws IOException {
        String topicId = request.getPathParam("topicId");
        Topic topic = topics.getTopic(topicId);
        if (topic == null) { HttpUtils.sendText(out, 404, "Тред не найден", "Нельзя ответить в несуществующий тред."); return; }
        String content = trim(request.getFormParam("content"));
        String author = trim(request.getFormParam("author"));
        if (content.isEmpty() || content.length() > 15000 || author.length() > 40) {
            HttpUtils.sendText(out, 400, "Некорректные данные", "Текст ответа обязателен, максимум 15000 символов; имя — максимум 40 символов.");
            return;
        }
        if (posts.addPost(topicId, content, author) == null) { HttpUtils.sendText(out, 500, "Ошибка", "Не удалось добавить ответ."); return; }
        HttpUtils.redirect(out, "/thread/" + topicId);
    }

    private void deletePost(HttpRequest request, OutputStream out) throws IOException {
        String topicId = request.getPathParam("topicId");
        String postId = request.getPathParam("postId");
        if (!posts.deletePost(topicId, postId)) {
            HttpUtils.sendText(out, 404, "Пост не найден", "Не удалось удалить пост.");
            return;
        }
        HttpUtils.redirect(out, "/thread/" + topicId);
    }

    private String trim(String value) { return value == null ? "" : value.trim(); }
}
