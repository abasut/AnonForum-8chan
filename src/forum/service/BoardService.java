package forum.service;

import forum.model.Board;
import forum.storage.Storage;
import java.util.List;

public class BoardService {
    private final Storage storage;
    public BoardService(Storage storage) { this.storage = storage; }
    public List<Board> getAllBoards() { return storage.getAllBoards(); }
    public Board getBoard(String boardId) { return storage.getBoard(boardId); }
    public Board createBoard(String id, String name, String description) {
        return storage.createBoard(id, name, description);
    }
    public boolean deleteBoard(String boardId) { return storage.deleteBoard(boardId); }
    public int getBoardCount() { return storage.getAllBoards().size(); }
    public static final int MAX_BOARDS = 10;
}
