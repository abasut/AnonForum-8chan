package forum.handlers;

import forum.model.Post;
import server.util.HttpUtils;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

final class HtmlRenderer {
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm")
        .withZone(ZoneId.systemDefault());
    private HtmlRenderer() { }

    static String page(String title, String content) {
        return "<!doctype html>\n<html lang=\"ru\"><head><meta charset=\"utf-8\"><meta name=\"viewport\" content=\"width=device-width, initial-scale=1\">" +
            "<title>" + HttpUtils.escapeHtml(title) + " — 8chan</title><link rel=\"stylesheet\" href=\"/static/css/style.css\"></head>" +
            "<body><header class=\"site-header\"><div class=\"wrap header-inner\"><a class=\"logo\" href=\"/\">8<span>chan</span></a>" +
            "<span class=\"tagline\">Анонимный текстовый форум</span></div></header><main class=\"wrap\">" + content +
            "</main><footer class=\"wrap footer\">8chan · Учебный проект</footer></body></html>";
    }

    static String post(Post post, int number, String topicId) {
        return "<article class=\"post\"><div class=\"post-head\"><span class=\"post-number\">№" + number + "</span> " +
            "<strong class=\"author\">" + HttpUtils.escapeHtml(post.getAuthor()) + "</strong> " +
            "<time>" + DATE.format(Instant.ofEpochMilli(post.getCreatedAt())) + "</time>" +
            "<form class=\"inline-delete\" method=\"post\" action=\"/thread/" + HttpUtils.escapeHtml(topicId) +
            "/post/" + HttpUtils.escapeHtml(post.getId()) + "/delete\" onsubmit=\"return confirm('Удалить этот пост?');\">" +
            "<button type=\"submit\" class=\"btn-danger btn-small\">Удалить</button></form></div>" +
            "<div class=\"post-content\">" + HttpUtils.escapeHtml(post.getContent()) + "</div></article>";
    }

    static String date(long millis) { return DATE.format(Instant.ofEpochMilli(millis)); }
}
