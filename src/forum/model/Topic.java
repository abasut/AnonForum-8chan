package forum.model;

public class Topic {
    private final String id;
    private final String boardId;
    private final String title;
    private final long createdAt;
    private final int postCount;

    public Topic(String id, String boardId, String title, long createdAt, int postCount) {
        this.id = id;
        this.boardId = boardId;
        this.title = title;
        this.createdAt = createdAt;
        this.postCount = postCount;
    }

    public String getId() { return id; }
    public String getBoardId() { return boardId; }
    public String getTitle() { return title; }
    public long getCreatedAt() { return createdAt; }
    public int getPostCount() { return postCount; }

    public Topic withPostCount(int newCount) {
        return new Topic(id, boardId, title, createdAt, newCount);
    }
}
