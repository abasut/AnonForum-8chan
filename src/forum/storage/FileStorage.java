package forum.storage;

import forum.model.Board;
import forum.model.Post;
import forum.model.Topic;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/** File-based storage. Text fields are Base64 encoded so every entity occupies one safe TSV line. */
public class FileStorage implements Storage {
    private final Path root;
    private final Path boardsFile;
    private final Path topicsFile;
    private final Path postsDirectory;
    private final Base64.Encoder encoder = Base64.getUrlEncoder().withoutPadding();
    private final Base64.Decoder decoder = Base64.getUrlDecoder();

    public FileStorage(Path root) throws IOException {
        this.root = root.toAbsolutePath().normalize();
        this.boardsFile = this.root.resolve("boards").resolve("boards.tsv");
        this.topicsFile = this.root.resolve("threads").resolve("topics.tsv");
        this.postsDirectory = this.root.resolve("posts");
        Files.createDirectories(this.root);
        Files.createDirectories(postsDirectory);
        if (!Files.exists(boardsFile)) writeLines(boardsFile, List.of());
        if (!Files.exists(topicsFile)) writeLines(topicsFile, List.of());
        seedBoardsIfEmpty();
    }

    private void seedBoardsIfEmpty() throws IOException {
        if (!readLines(boardsFile).isEmpty()) return;
        List<String> rows = List.of(
            encode("b") + "\t" + encode("Бред") + "\t" + encode("Общение на любые темы"),
            encode("po") + "\t" + encode("Политика") + "\t" + encode("Обсуждение политики и общества"),
            encode("tech") + "\t" + encode("Техника") + "\t" + encode("Компьютеры, технологии и наука")
        );
        writeLines(boardsFile, rows);
    }

    @Override
    public synchronized List<Board> getAllBoards() {
        List<Board> result = new ArrayList<>();
        for (String row : readLines(boardsFile)) {
            try {
                String[] p = row.split("\\t", -1);
                if (p.length == 3) result.add(new Board(decode(p[0]), decode(p[1]), decode(p[2])));
            } catch (RuntimeException ignored) { /* Ignore a damaged record instead of failing the whole forum. */ }
        }
        return result;
    }

    @Override
    public synchronized Board getBoard(String boardId) {
        if (boardId == null) return null;
        return getAllBoards().stream().filter(b -> b.getId().equals(boardId)).findFirst().orElse(null);
    }

    @Override
    public synchronized Board createBoard(String id, String name, String description) {
        if (id == null || name == null || description == null) return null;
        String cleanId = id.trim().toLowerCase();
        String cleanName = name.trim();
        String cleanDesc = description.trim();
        // id: 1–16 символов, только латиница, цифры и _
        if (!cleanId.matches("[a-z0-9_]{1,16}")) return null;
        if (cleanName.isEmpty() || cleanName.length() > 40) return null;
        if (cleanDesc.length() > 120) return null;

        List<Board> existing = getAllBoards();
        if (existing.size() >= 10) return null; // лимит 10 досок
        if (existing.stream().anyMatch(b -> b.getId().equals(cleanId))) return null;

        Board board = new Board(cleanId, cleanName, cleanDesc);
        List<String> rows = new ArrayList<>();
        for (Board b : existing) {
            rows.add(encode(b.getId()) + "\t" + encode(b.getName()) + "\t" + encode(b.getDescription()));
        }
        rows.add(encode(board.getId()) + "\t" + encode(board.getName()) + "\t" + encode(board.getDescription()));
        writeLines(boardsFile, rows);
        return board;
    }

    @Override
    public synchronized List<Topic> getTopicsByBoard(String boardId) {
        return readTopics().stream()
            .filter(t -> t.getBoardId().equals(boardId))
            .sorted(Comparator.comparingLong(Topic::getCreatedAt).reversed())
            .toList();
    }

    @Override
    public synchronized Topic getTopic(String topicId) {
        if (topicId == null) return null;
        return readTopics().stream().filter(t -> t.getId().equals(topicId)).findFirst().orElse(null);
    }

    @Override
    public synchronized Topic createTopic(String boardId, String title, String firstPostContent, String author) {
        if (getBoard(boardId) == null) return null;
        String id = UUID.randomUUID().toString();
        long now = System.currentTimeMillis();
        Topic topic = new Topic(id, boardId, title, now, 1);
        Post firstPost = new Post(UUID.randomUUID().toString(), id, normalizeAuthor(author), firstPostContent, now);
        List<Topic> topics = readTopics();
        topics.add(topic);
        writeTopics(topics);
        List<Post> posts = new ArrayList<>();
        posts.add(firstPost);
        writePosts(id, posts);
        return topic;
    }

    @Override
    public synchronized List<Post> getPostsByTopic(String topicId) {
        if (getTopic(topicId) == null) return List.of();
        return readPosts(topicId).stream().sorted(Comparator.comparingLong(Post::getCreatedAt)).toList();
    }

    @Override
    public synchronized Post addPost(String topicId, String content, String author) {
        Topic current = getTopic(topicId);
        if (current == null) return null;
        long now = System.currentTimeMillis();
        Post post = new Post(UUID.randomUUID().toString(), topicId, normalizeAuthor(author), content, now);
        List<Post> posts = readPosts(topicId);
        posts.add(post);
        writePosts(topicId, posts);
        List<Topic> topics = readTopics();
        for (int i = 0; i < topics.size(); i++) {
            if (topics.get(i).getId().equals(topicId)) {
                topics.set(i, topics.get(i).withPostCount(topics.get(i).getPostCount() + 1));
                break;
            }
        }
        writeTopics(topics);
        return post;
    }

    @Override
    public synchronized boolean deleteBoard(String boardId) {
        if (boardId == null || getBoard(boardId) == null) return false;
        // удаляем все треды доски и их файлы постов
        List<Topic> topics = readTopics();
        List<Topic> remainingTopics = new ArrayList<>();
        for (Topic t : topics) {
            if (t.getBoardId().equals(boardId)) {
                if (isSafeId(t.getId())) {
                    try { Files.deleteIfExists(postsDirectory.resolve(t.getId() + ".tsv")); }
                    catch (IOException ignored) { }
                }
            } else {
                remainingTopics.add(t);
            }
        }
        writeTopics(remainingTopics);
        // переписываем список досок без удалённой
        List<String> boardRows = new ArrayList<>();
        for (String row : readLines(boardsFile)) {
            try {
                String[] p = row.split("\\t", -1);
                if (p.length == 3 && !decode(p[0]).equals(boardId)) boardRows.add(row);
            } catch (RuntimeException ignored) { }
        }
        writeLines(boardsFile, boardRows);
        return true;
    }

    @Override
    public synchronized boolean deleteTopic(String topicId) {
        if (topicId == null || getTopic(topicId) == null) return false;
        List<Topic> topics = readTopics();
        topics.removeIf(t -> t.getId().equals(topicId));
        writeTopics(topics);
        if (isSafeId(topicId)) {
            try {
                Files.deleteIfExists(postsDirectory.resolve(topicId + ".tsv"));
            } catch (IOException ignored) { }
        }
        return true;
    }

    @Override
    public synchronized boolean deletePost(String topicId, String postId) {
        if (topicId == null || postId == null || getTopic(topicId) == null) return false;
        List<Post> posts = readPosts(topicId);
        boolean removed = posts.removeIf(p -> p.getId().equals(postId));
        if (!removed) return false;
        writePosts(topicId, posts);
        List<Topic> topics = readTopics();
        for (int i = 0; i < topics.size(); i++) {
            if (topics.get(i).getId().equals(topicId)) {
                topics.set(i, topics.get(i).withPostCount(Math.max(0, posts.size())));
                break;
            }
        }
        writeTopics(topics);
        return true;
    }

    private String normalizeAuthor(String author) {
        return author == null || author.isBlank() ? "Anonymous" : author.trim();
    }

    private List<Topic> readTopics() {
        List<Topic> result = new ArrayList<>();
        for (String row : readLines(topicsFile)) {
            try {
                String[] p = row.split("\\t", -1);
                if (p.length == 5) result.add(new Topic(decode(p[0]), decode(p[1]), decode(p[2]),
                    Long.parseLong(p[3]), Integer.parseInt(p[4])));
            } catch (RuntimeException ignored) { }
        }
        return result;
    }

    private void writeTopics(List<Topic> topics) {
        List<String> rows = topics.stream().map(t -> encode(t.getId()) + "\t" + encode(t.getBoardId()) + "\t" +
            encode(t.getTitle()) + "\t" + t.getCreatedAt() + "\t" + t.getPostCount()).toList();
        writeLines(topicsFile, rows);
    }

    private List<Post> readPosts(String topicId) {
        if (!isSafeId(topicId)) return new ArrayList<>();
        Path file = postsDirectory.resolve(topicId + ".tsv").normalize();
        if (!file.startsWith(postsDirectory)) return new ArrayList<>();
        List<Post> result = new ArrayList<>();
        for (String row : readLines(file)) {
            try {
                String[] p = row.split("\\t", -1);
                if (p.length == 5) result.add(new Post(decode(p[0]), decode(p[1]), decode(p[2]), decode(p[3]), Long.parseLong(p[4])));
            } catch (RuntimeException ignored) { }
        }
        return result;
    }

    private void writePosts(String topicId, List<Post> posts) {
        if (!isSafeId(topicId)) throw new IllegalArgumentException("Invalid topic id");
        Path file = postsDirectory.resolve(topicId + ".tsv");
        List<String> rows = posts.stream().map(p -> encode(p.getId()) + "\t" + encode(p.getTopicId()) + "\t" +
            encode(p.getAuthor()) + "\t" + encode(p.getContent()) + "\t" + p.getCreatedAt()).toList();
        writeLines(file, rows);
    }

    private boolean isSafeId(String id) { return id != null && id.matches("[a-fA-F0-9-]{1,64}"); }
    private String encode(String value) { return encoder.encodeToString(value.getBytes(StandardCharsets.UTF_8)); }
    private String decode(String value) { return new String(decoder.decode(value), StandardCharsets.UTF_8); }

    private List<String> readLines(Path file) {
        try { return Files.exists(file) ? Files.readAllLines(file, StandardCharsets.UTF_8) : new ArrayList<>(); }
        catch (IOException e) { throw new IllegalStateException("Не удалось прочитать " + file, e); }
    }

    private void writeLines(Path file, List<String> lines) {
        try {
            Files.createDirectories(file.getParent());
            Path temp = Files.createTempFile(file.getParent(), "forum-", ".tmp");
            try {
                Files.write(temp, lines, StandardCharsets.UTF_8);
                try { Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE); }
                catch (AtomicMoveNotSupportedException e) { Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING); }
            } finally { Files.deleteIfExists(temp); }
        } catch (IOException e) { throw new IllegalStateException("Не удалось сохранить " + file, e); }
    }
}
