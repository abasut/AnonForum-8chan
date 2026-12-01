package forum.service;

import forum.model.Topic;
import forum.storage.Storage;
import java.util.List;

public class TopicService {
    private final Storage storage;
    public TopicService(Storage storage) { this.storage = storage; }
    public List<Topic> getTopicsByBoard(String boardId) { return storage.getTopicsByBoard(boardId); }
    public Topic getTopic(String topicId) { return storage.getTopic(topicId); }
    public Topic createTopic(String boardId, String title, String firstPostContent, String author) {
        return storage.createTopic(boardId, title, firstPostContent, author);
    }
    public boolean deleteTopic(String topicId) { return storage.deleteTopic(topicId); }
}
