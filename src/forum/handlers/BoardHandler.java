package forum.handlers;

import forum.model.Board;
import forum.model.Topic;
import forum.service.BoardService;
import forum.service.TopicService;
import server.HttpRequest;
import server.RouteHandler;
import server.Router;
import server.util.HttpUtils;
import java.io.IOException;
import java.io.OutputStream;
import java.util.List;

public class BoardHandler {
    private final BoardService boards;
    private final TopicService topics;
    public BoardHandler(BoardService boards, TopicService topics) { this.boards = boards; this.topics = topics; }

    public void register(Router router) {
        router.get("/", this::home);
        router.get("/board/{boardId}", this::showBoard);
        router.post("/board/{boardId}/create", this::createTopic);
        router.post("/boards/create", this::createBoard);
        router.post("/board/{boardId}/delete", this::deleteBoard);
        router.post("/thread/{topicId}/delete", this::deleteTopic);
    }

    private void home(HttpRequest request, OutputStream out) throws IOException {
        List<Board> allBoards = boards.getAllBoards();
        StringBuilder body = new StringBuilder("<section class=\"hero hero-center\"><p class=\"eyebrow\">WELCOME TO THE BOARD</p><h1>Общайся анонимно.</h1>" +
            "<p>Выбери доску, чтобы посмотреть обсуждения или создать свой тред.</p></section><section><h2>Доски</h2><div class=\"board-grid\">");
        for (Board board : allBoards) {
            int count = topics.getTopicsByBoard(board.getId()).size();
            body.append("<a class=\"board-card\" href=\"/board/").append(HttpUtils.escapeHtml(board.getId())).append("\"><span class=\"board-id\">/")
                .append(HttpUtils.escapeHtml(board.getId())).append("/</span><h3>").append(HttpUtils.escapeHtml(board.getName()))
                .append("</h3><p>").append(HttpUtils.escapeHtml(board.getDescription())).append("</p><small>")
                .append(count).append(" тред(ов)</small></a>");
        }
        body.append("</div></section>");

        // Форма создания доски (если ещё не достигнут лимит 10)
        if (allBoards.size() < BoardService.MAX_BOARDS) {
            body.append("<section class=\"panel\"><h2>Создать доску</h2>")
                .append("<p class=\"muted\">Можно создать ещё ").append(BoardService.MAX_BOARDS - allBoards.size())
                .append(" из ").append(BoardService.MAX_BOARDS).append("</p>")
                .append("<form method=\"post\" action=\"/boards/create\">")
                .append("<label>Код доски (латиница, цифры, _) <input name=\"id\" maxlength=\"16\" required pattern=\"[a-zA-Z0-9_]{1,16}\" placeholder=\"например: games\"></label>")
                .append("<label>Название <input name=\"name\" maxlength=\"40\" required placeholder=\"Игры\"></label>")
                .append("<label>Описание <input name=\"description\" maxlength=\"120\" placeholder=\"Обсуждение игр\"></label>")
                .append("<button type=\"submit\">Создать доску</button></form></section>");
        } else {
            body.append("<section class=\"panel\"><p class=\"muted\">Достигнут лимит досок (").append(BoardService.MAX_BOARDS).append(").</p></section>");
        }

        HttpUtils.sendHtml(out, 200, HtmlRenderer.page("Главная", body.toString()));
    }

    private void createBoard(HttpRequest request, OutputStream out) throws IOException {
        String id = trim(request.getFormParam("id"));
        String name = trim(request.getFormParam("name"));
        String description = trim(request.getFormParam("description"));
        if (id.isEmpty() || name.isEmpty()) {
            HttpUtils.sendText(out, 400, "Некорректные данные", "Укажи код и название доски.");
            return;
        }
        Board created = boards.createBoard(id, name, description);
        if (created == null) {
            HttpUtils.sendText(out, 400, "Не удалось создать доску",
                "Проверь: код должен быть 1–16 символов (a-z, 0-9, _), максимум 10 досок; код не должен повторяться.");
            return;
        }
        HttpUtils.redirect(out, "/board/" + created.getId());
    }

    private void showBoard(HttpRequest request, OutputStream out) throws IOException {
        String boardId = request.getPathParam("boardId");
        Board board = boards.getBoard(boardId);
        if (board == null) { HttpUtils.sendText(out, 404, "Доска не найдена", "Такой доски не существует."); return; }
        List<Topic> list = topics.getTopicsByBoard(boardId);
        StringBuilder body = new StringBuilder("<nav class=\"breadcrumbs\"><a href=\"/\">Все доски</a> / <strong>/")
            .append(HttpUtils.escapeHtml(boardId)).append("/</strong></nav><section class=\"board-title\"><p class=\"eyebrow\">BOARD / ")
            .append(HttpUtils.escapeHtml(boardId)).append("</p><h1>").append(HttpUtils.escapeHtml(board.getName())).append("</h1><p>")
            .append(HttpUtils.escapeHtml(board.getDescription())).append("</p>")
            .append("<form method=\"post\" action=\"/board/").append(HttpUtils.escapeHtml(boardId))
            .append("/delete\" onsubmit=\"return confirm('Удалить доску и ВСЕ её треды?');\" style=\"margin-top:12px\">")
            .append("<button type=\"submit\" class=\"btn-danger\">Удалить доску</button></form></section>");
        body.append("<section class=\"panel\"><h2>Создать тред</h2><form method=\"post\" action=\"/board/")
            .append(HttpUtils.escapeHtml(boardId)).append("/create\"><label>Заголовок<input name=\"title\" maxlength=\"180\" required placeholder=\"О чём поговорим?\"></label>")
            .append("<label>Текст первого поста<textarea name=\"content\" rows=\"5\" maxlength=\"15000\" required placeholder=\"Начни обсуждение...\"></textarea></label>")
            .append("<label>Имя / трипкод <span class=\"muted\">необязательно</span><input name=\"author\" maxlength=\"40\" placeholder=\"Anonymous\"></label>")
            .append("<button type=\"submit\">Создать тред</button></form></section>");
        body.append("<section><div class=\"section-heading\"><h2>Треды</h2><span>").append(list.size()).append(" всего</span></div>");
        if (list.isEmpty()) body.append("<div class=\"empty\">Пока нет обсуждений. Создай первый тред.</div>");
        else {
            body.append("<div class=\"topic-list\">");
            for (Topic topic : list) {
                body.append("<div class=\"topic-row\"><a href=\"/thread/").append(HttpUtils.escapeHtml(topic.getId())).append("\"><div><h3>")
                    .append(HttpUtils.escapeHtml(topic.getTitle())).append("</h3><small>Создан: ").append(HtmlRenderer.date(topic.getCreatedAt()))
                    .append("</small></div></a><div class=\"topic-actions\"><span class=\"reply-count\">").append(topic.getPostCount()).append(" пост(ов)</span>")
                    .append("<form method=\"post\" action=\"/thread/").append(HttpUtils.escapeHtml(topic.getId()))
                    .append("/delete\" onsubmit=\"return confirm('Удалить этот тред?');\">")
                    .append("<button type=\"submit\" class=\"btn-danger btn-small\">Удалить</button></form></div></div>");
            }
            body.append("</div>");
        }
        body.append("</section>");
        HttpUtils.sendHtml(out, 200, HtmlRenderer.page("/" + boardId + "/", body.toString()));
    }

    private void deleteBoard(HttpRequest request, OutputStream out) throws IOException {
        String boardId = request.getPathParam("boardId");
        if (!boards.deleteBoard(boardId)) {
            HttpUtils.sendText(out, 404, "Доска не найдена", "Не удалось удалить доску.");
            return;
        }
        HttpUtils.redirect(out, "/");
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

    private void createTopic(HttpRequest request, OutputStream out) throws IOException {
        String boardId = request.getPathParam("boardId");
        if (boards.getBoard(boardId) == null) { HttpUtils.sendText(out, 404, "Доска не найдена", "Такой доски не существует."); return; }
        String title = trim(request.getFormParam("title"));
        String content = trim(request.getFormParam("content"));
        String author = trim(request.getFormParam("author"));
        if (title.isEmpty() || content.isEmpty() || title.length() > 180 || content.length() > 15000 || author.length() > 40) {
            HttpUtils.sendText(out, 400, "Некорректные данные", "Укажи заголовок и текст. Максимум: 180 символов для заголовка, 15000 для текста и 40 для имени.");
            return;
        }
        Topic created = topics.createTopic(boardId, title, content, author);
        if (created == null) { HttpUtils.sendText(out, 500, "Ошибка", "Не удалось создать тред."); return; }
        HttpUtils.redirect(out, "/thread/" + created.getId());
    }

    private String trim(String value) { return value == null ? "" : value.trim(); }
}
