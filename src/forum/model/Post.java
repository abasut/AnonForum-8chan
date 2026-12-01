package forum.model;

public class Post {
    private final String id;
    private final String topicId;
    private final String author;
    private final String content;
    private final long createdAt;

    public Post(String id, String topicId, String author, String content, long createdAt) {
        this.id = id;
        this.topicId = topicId;
        this.author = author;
        this.content = content;
        this.createdAt = createdAt;
    }

    public String getId() { return id; }
    public String getTopicId() { return topicId; }
    public String getAuthor() { return author; }
    public String getContent() { return content; }
    public long getCreatedAt() { return createdAt; }
}
