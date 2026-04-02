package Framework.Chess;

/*
Compact (16bit) move representation to preserve memory during search.

The format is as follows (ffffttttttssssss)
Bits 0-5: start square index
Bits 6-11: target square index
Bits 12-15: flag (promotion type, etc)
*/

/**
 * Compact 16-bit move representation.
 * Changed from readonly struct to sealed class for Java compatibility.
 */
public final class Move {
    
    // 16bit move value stored as int for Java compatibility
    private final int moveValue;

    // Flags
    public static final int NoFlag = 0b0000;
    public static final int EnPassantCaptureFlag = 0b0001;
    public static final int CastleFlag = 0b0010;
    public static final int PawnTwoUpFlag = 0b0011;

    public static final int PromoteToQueenFlag = 0b0100;
    public static final int PromoteToKnightFlag = 0b0101;
    public static final int PromoteToRookFlag = 0b0110;
    public static final int PromoteToBishopFlag = 0b0111;

    // Masks stored as int for Java compatibility
    static final int startSquareMask = 0b0000000000111111;
    static final int targetSquareMask = 0b0000111111000000;
    static final int flagMask = 0b1111000000000000;

    /**
     * Creates a Move from a raw 16-bit value.
     */
    public Move(int moveValue) {
        this.moveValue = moveValue;
    }

    /**
     * Creates a Move from start and target squares.
     */
    public Move(int startSquare, int targetSquare) {
        this.moveValue = startSquare | targetSquare << 6;
    }

    /**
     * Creates a Move with a flag (for promotions, en passant, castling).
     */
    public Move(int startSquare, int targetSquare, int flag) {
        this.moveValue = startSquare | targetSquare << 6 | flag << 12;
    }

    /**
     * Returns the raw 16-bit move value as int.
     */
    public int value() {
        return moveValue;
    }

    /**
     * Tests if this is a null/invalid move.
     */
    public boolean isNull() {
        return moveValue == 0;
    }

    /**
     * Returns the start square index (0-63).
     */
    public int startSquareIndex() {
        return moveValue & startSquareMask;
    }

    /**
     * Returns the target square index (0-63).
     */
    public int targetSquareIndex() {
        return (moveValue & targetSquareMask) >> 6;
    }

    /**
     * Tests if this move is a promotion.
     */
    public boolean isPromotion() {
        return moveFlag() >= PromoteToQueenFlag;
    }

    /**
     * Tests if this move is an en passant capture.
     */
    public boolean isEnPassant() {
        return moveFlag() == EnPassantCaptureFlag;
    }

    /**
     * Returns the move flag.
     */
    public int moveFlag() {
        return moveValue >> 12;
    }

    /**
     * Returns the promotion piece type, or None if not a promotion.
     */
    public int getPromotionPieceType() {
        switch (moveFlag()) {
            case PromoteToRookFlag:
                return PieceHelper.Rook;
            case PromoteToKnightFlag:
                return PieceHelper.Knight;
            case PromoteToBishopFlag:
                return PieceHelper.Bishop;
            case PromoteToQueenFlag:
                return PieceHelper.Queen;
            default:
                return PieceHelper.None;
        }
    }

    /**
     * Creates a null/invalid move.
     */
    public static Move nullMove() {
        return new Move(0);
    }

    /**
     * Tests if two moves are the same.
     */
    public static boolean sameMove(Move a, Move b) {
        return a.moveValue == b.moveValue;
    }

}
