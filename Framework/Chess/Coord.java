package Framework.Chess;

import Framework.Chess.Helpers.BoardHelper;

/**
 * Structure for representing squares on the chess board as file/rank integer pairs.
 * (0, 0) = a1, (7, 7) = h8.
 * Coords can also be used as offsets. For example, while a Coord of (-1, 0) is not
 * a valid square, it can be used to represent the concept of moving 1 square left.
 * Changed from readonly struct to sealed class for Java compatibility.
 */
public final class Coord implements Comparable<Coord> {
    
    /**
     * File index (0-7 representing files 'a' to 'h')
     */
    public final int fileIndex;
    
    /**
     * Rank index (0-7 representing ranks 1 to 8)
     */
    public final int rankIndex;

    /**
     * Creates a Coord from file and rank indices.
     */
    public Coord(int fileIndex, int rankIndex) {
        this.fileIndex = fileIndex;
        this.rankIndex = rankIndex;
    }

    /**
     * Creates a Coord from a square index (0-63).
     */
    public Coord(int squareIndex) {
        this.fileIndex = BoardHelper.fileIndex(squareIndex);
        this.rankIndex = BoardHelper.rankIndex(squareIndex);
    }

    /**
     * Compares this Coord to another.
     */
    @Override
    public int compareTo(Coord other) {
        return (fileIndex == other.fileIndex && rankIndex == other.rankIndex) ? 0 : 1;
    }

    /**
     * Java-compatible instance method for addition (replacing C# operator overloading).
     */
    public Coord add(Coord other) {
        return new Coord(fileIndex + other.fileIndex, rankIndex + other.rankIndex);
    }

    /**
     * Java-compatible instance method for subtraction (replacing C# operator overloading).
     */
    public Coord subtract(Coord other) {
        return new Coord(fileIndex - other.fileIndex, rankIndex - other.rankIndex);
    }

    /**
     * Java-compatible instance method for multiplication (replacing C# operator overloading).
     */
    public Coord multiply(int m) {
        return new Coord(fileIndex * m, rankIndex * m);
    }

    /**
     * Tests if this coord represents a valid square on the board.
     */
    public boolean isValidSquare() {
        return fileIndex >= 0 && fileIndex < 8 && rankIndex >= 0 && rankIndex < 8;
    }

    /**
     * Returns the square index (0-63) for this coord.
     */
    public int squareIndex() {
        return BoardHelper.indexFromCoord(this);
    }
}
