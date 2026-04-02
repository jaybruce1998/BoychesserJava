package API;

import Framework.Chess.*;

/**
 * Represents a chess move.
 * Changed from readonly struct to sealed class for Java compatibility.
 */
public final class Move {
    
    public Square startSquare() {
        return new Square(move.startSquareIndex());
    }
    
    public Square targetSquare() {
        return new Square(move.targetSquareIndex());
    }
    
    public PieceType movePieceType() {
        return PieceType.values()[pieceTypeData & 0b111];
    }
    
    public PieceType capturePieceType() {
        return PieceType.values()[(pieceTypeData >> 3) & 0b111];
    }
    
    public PieceType promotionPieceType() {
        return PieceType.values()[move.getPromotionPieceType()];
    }
    
    public boolean isCapture() {
        return (pieceTypeData >> 3) != 0;
    }

    public boolean isPromotion() {
        return move.isPromotion();
    }
    
    public boolean isNull() {
        return move.isNull();
    }
    
    public int rawValue() {
        return move.value();
    }

    /**
     * Null move singleton. In Java, this would be a static final field.
     */
    public static final Move NullMove = new Move();

    private final Framework.Chess.Move move;
    private final int pieceTypeData;

    /**
     * Create a null/invalid move.
     * This is simply an invalid move that can be used as a placeholder until a valid move has been found
     */
    public Move() {
        this.move = new Framework.Chess.Move(0);
        this.pieceTypeData = 0;
    }

    /**
     * Internal move constructor. Do not use.
     */
    public Move(Framework.Chess.Move move, int movePieceType, int capturePieceType) {
        this.move = move;
        pieceTypeData = movePieceType | (capturePieceType << 3);
    }

    /**
     * Create move from raw value.
     */
    public Move(int rawValue) {
        this.move = new Framework.Chess.Move(rawValue);
        this.pieceTypeData = 0;
    }

    /**
     * Tests if two moves are the same.
     * This is true if they move to/from the same square, and move/capture/promote the same piece type
     */
    public boolean equals(Move other) {
        return rawValue() == other.rawValue() && pieceTypeData == other.pieceTypeData;
    }

    /**
     * Tests if this move equals another object.
     */
    @Override
    public boolean equals(Object obj) {
        if (obj instanceof Move) {
            Move other = (Move) obj;
            return rawValue() == other.rawValue() && pieceTypeData == other.pieceTypeData;
        }
        return false;
    }

    /**
     * Returns hash code based on move value and piece type data.
     */
    @Override
    public int hashCode() {
        return rawValue() ^ pieceTypeData;
    }
}
