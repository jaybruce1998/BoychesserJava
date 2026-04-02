package Framework.Chess;

/**
 * Represents the state of a chess game for undoing moves.
 * Changed from readonly struct to sealed class for Java compatibility.
 */
public final class GameState {
    
    public final int capturedPieceType;
    public final int enPassantFile;
    public final int castlingRights;
    public final int fiftyMoveCounter;
    public final long zobristKey;

    public static final int ClearWhiteKingsideMask = 0b1110;
    public static final int ClearWhiteQueensideMask = 0b1101;
    public static final int ClearBlackKingsideMask = 0b1011;
    public static final int ClearBlackQueensideMask = 0b0111;

    /**
     * Creates a GameState with all required fields.
     */
    public GameState(int capturedPieceType, int enPassantFile, int castlingRights, int fiftyMoveCounter, long zobristKey) {
        this.capturedPieceType = capturedPieceType;
        this.enPassantFile = enPassantFile;
        this.castlingRights = castlingRights;
        this.fiftyMoveCounter = fiftyMoveCounter;
        this.zobristKey = zobristKey;
    }

    /**
     * Default constructor for empty GameState.
     */
    public GameState() {
        this.capturedPieceType = 0;
        this.enPassantFile = 0;
        this.castlingRights = 0;
        this.fiftyMoveCounter = 0;
        this.zobristKey = 0;
    }

    /**
     * Tests if the given color has kingside castling rights.
     */
    public boolean hasKingsideCastleRight(boolean white) {
        int mask = white ? 1 : 4;
        return (castlingRights & mask) != 0;
    }

    /**
     * Tests if the given color has queenside castling rights.
     */
    public boolean hasQueensideCastleRight(boolean white) {
        int mask = white ? 2 : 8;
        return (castlingRights & mask) != 0;
    }
}
