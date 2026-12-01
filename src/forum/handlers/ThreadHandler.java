package forum.handlers;

import forum.model.Topic;
import forum.service.BoardService;
import forum.service.PostService;
import forum.service.TopicService;
import server.HttpRequest;
import server.Router;
import server.util.HttpUtils;
import java.io.IOException;
import java.io.OutputStream;

public class ThreadHandler {
    private final TopicService topics;
    private final PostService posts;
    private final BoardService boards;
    public ThreadHandler(TopicService topics, PostService posts, BoardService boards) {
        this.topics = topics; this.posts = posts; this.boards = boards;
    }

    public void register(Router router) {
        router.get("/thread/{topicId}", this::showThread);
        router.post("/thread/{topicId}/delete", this::deleteTopic);
    }

    private void showThread(HttpRequest request, OutputStream out) throws IOException {
        String topicId = request.getPathParam("topicId");
        Topic topic = topics.getTopic(topicId);
        if (topic == null) { HttpUtils.sendText(out, 404, "Тред не найден", "Возможно, он был удалён или ссылка неверна."); return; }
        var board = boards.getBoard(topic.getBoardId());
        String boardName = board == null ? topic.getBoardId() : board.getName();
        StringBuilder body = new StringBuilder("<nav class=\"breadcrumbs\"><a href=\"/\">Все доски</a> / <a href=\"/board/")
            .append(HttpUtils.escapeHtml(topic.getBoardId())).append("\">/").append(HttpUtils.escapeHtml(topic.getBoardId()))
            .append("/</a></nav><section class=\"thread-title\"><p class=\"eyebrow\">").append(HttpUtils.escapeHtml(boardName))
            .append(" · THREAD</p><h1>").append(HttpUtils.escapeHtml(topic.getTitle())).append("</h1><p class=\"muted\">Создан: ")
            .append(HtmlRenderer.date(topic.getCreatedAt())).append(" · ").append(topic.getPostCount()).append(" пост(ов)</p>")
            .append("<form method=\"post\" action=\"/thread/").append(HttpUtils.escapeHtml(topicId))
            .append("/delete\" onsubmit=\"return confirm('Удалить весь тред со всеми постами?');\" style=\"margin-top:12px\">")
            .append("<button type=\"submit\" class=\"btn-danger\">Удалить тред</button></form></section>");
        body.append("<section class=\"posts\">");
        var topicPosts = posts.getPostsByTopic(topicId);
        for (int i = 0; i < topicPosts.size(); i++) body.append(HtmlRenderer.post(topicPosts.get(i), i + 1, topicId));
        body.append("</section><section class=\"panel\"><h2>Ответить</h2><form method=\"post\" action=\"/thread/")
            .append(HttpUtils.escapeHtml(topicId)).append("/reply\"><label>Текст ответа<textarea name=\"content\" rows=\"5\" maxlength=\"15000\" required placeholder=\"Твой ответ...\"></textarea></label>")
            .append("<label>Имя / трипкод <span class=\"muted\">необязательно</span><input name=\"author\" maxlength=\"40\" placeholder=\"Anonymous\"></label>")
            .append("<button type=\"submit\">Отправить ответ</button></form></section>");
        HttpUtils.sendHtml(out, 200, HtmlRenderer.page(topic.getTitle(), body.toString()));
    }

    private void deleteTopic(HttpRequest request, OutputStream out) throws IOException {
        String topicId = request.getPathParam("topicId");
        Topic topic = topics.getTopic(topicId);
        String boardId = topic != null ? topic.getBoardId() : null;
        if (!topics.deleteTopic(topicId)) {
            HttpUtils.sendText(out, 404, "Тред не найден", "Не удалось удалить тред.");
            return;
        }
        HttpUtils.redirect(out, boardId != null ? "/board/" + boardId : "/");
    }
}
