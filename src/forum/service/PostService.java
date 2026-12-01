package forum.service;

import forum.model.Post;
import forum.storage.Storage;
import java.util.List;

public class PostService {
    private final Storage storage;
    public PostService(Storage storage) { this.storage = storage; }
    public List<Post> getPostsByTopic(String topicId) { return storage.getPostsByTopic(topicId); }
    public Post addPost(String topicId, String content, String author) { return storage.addPost(topicId, content, author); }
    public boolean deletePost(String topicId, String postId) { return storage.deletePost(topicId, postId); }
}
