package API;

import Framework.Chess.Helpers.BoardHelper;

/**
 * Represents a chess square.
 * Changed from readonly struct to sealed class for Java compatibility.
 */
public final class Square {
    
    /**
     * Value from 0 to 7 representing files 'a' to 'h'
     */
    public int file() {
        return BoardHelper.fileIndex(index);
    }
    
    /**
     * Value from 0 to 7 representing ranks 1 to 8
     */
    public int rank() {
        return BoardHelper.rankIndex(index);
    }
    
    /**
     * Value from 0 to 63. The values map to the board like so:
     * 0 => 7 : a1 => h1, 8 => 15 : a2 => h2, ..., 56 => 63 : a8 => h8
     */
    public final int index;

    /**
     * Create a square from an index [0, 63]
     */
    public Square(int index) {
        this.index = index;
    }

    /**
     * Tests if two squares are equal (same index).
     */
    public boolean equals(Square other) {
        return index == other.index;
    }

    /**
     * Tests if this square equals another object.
     */
    @Override
    public boolean equals(Object obj) {
        if (obj instanceof Square) {
            Square other = (Square) obj;
            return index == other.index;
        }
        return false;
    }

    /**
     * Returns hash code based on index.
     */
    @Override
    public int hashCode() {
        return index;
    }
}
