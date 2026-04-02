package API;

/**
 * Represents a chess piece with its type and color.
 * Changed from readonly struct to sealed class for Java compatibility.
 */
public final class Piece {
    
    /**
     * True if the piece is white, false if black.
     */
    public final boolean isWhite;
    
    /**
     * The type of the piece (Pawn, Knight, etc.)
     */
    public final PieceType pieceType;

    /**
     * Create a piece from its type and colour.
     */
    public Piece(PieceType pieceType, boolean isWhite) {
        this.pieceType = pieceType;
        this.isWhite = isWhite;
    }

    /**
     * Tests if two pieces are equal.
     */
    public boolean equals(Piece other) {
        return pieceType == other.pieceType && isWhite == other.isWhite;
    }

    /**
     * Tests if this piece equals another object.
     */
    @Override
    public boolean equals(Object obj) {
        if (obj instanceof Piece) {
            Piece other = (Piece) obj;
            return pieceType == other.pieceType && isWhite == other.isWhite;
        }
        return false;
    }

    /**
     * Returns hash code based on piece type and color.
     */
    @Override
    public int hashCode() {
        return (pieceType.ordinal() << 1) | (isWhite ? 1 : 0);
    }
}
