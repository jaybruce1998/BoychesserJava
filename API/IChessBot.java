package API;

/**
 * Interface for chess bots.
 */
public interface IChessBot {
    Move think(Board board, Timer timer);
}
