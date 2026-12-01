package forum.storage;

import forum.model.Board;
import forum.model.Post;
import forum.model.Topic;
import java.util.List;

public interface Storage {
    List<Board> getAllBoards();
    Board getBoard(String boardId);
    /** Creates a board. Returns null if limit reached, id invalid, or id already exists. */
    Board createBoard(String id, String name, String description);
    /** Deletes board and all its topics/posts. Returns false if board not found. */
    boolean deleteBoard(String boardId);
    List<Topic> getTopicsByBoard(String boardId);
    Topic getTopic(String topicId);
    Topic createTopic(String boardId, String title, String firstPostContent, String author);
    /** Deletes topic and all its posts. Returns false if topic not found. */
    boolean deleteTopic(String topicId);
    List<Post> getPostsByTopic(String topicId);
    Post addPost(String topicId, String content, String author);
    /** Deletes a single post. If it was the last post, topic remains. Returns false if not found. */
    boolean deletePost(String topicId, String postId);
}
