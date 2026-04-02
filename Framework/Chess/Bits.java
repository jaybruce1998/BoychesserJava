package Framework.Chess;

import Framework.Chess.Helpers.BoardHelper;

/**
 * Simple class to replace C# tuple for directions.
 * Changed from readonly struct to sealed class for Java compatibility.
 */
final class Direction {
    /**
     * X offset (file direction)
     */
    public final int x;
    
    /**
     * Y offset (rank direction)
     */
    public final int y;

    /**
     * Creates a Direction with the given x and y offsets.
     */
    public Direction(int x, int y) {
        this.x = x;
        this.y = y;
    }
}

/**
 * A collection of precomputed bitboards for use during movegen, search, etc.
 */
public class Bits {
    public static final long FileA = 0x101010101010101L;
    public static final long FileH = FileA << 7;
    public static final long NotAFile = ~FileA;
    public static final long NotHFile = ~FileH;

    public static final long Rank1 = 0b11111111L;
    public static final long Rank2 = Rank1 << (8 * 1);
    public static final long Rank3 = Rank1 << (8 * 2);
    public static final long Rank4 = Rank1 << (8 * 3);
    public static final long Rank5 = Rank1 << (8 * 4);
    public static final long Rank6 = Rank1 << (8 * 5);
    public static final long Rank7 = Rank1 << (8 * 6);
    public static final long Rank8 = Rank1 << (8 * 7);

    public static final long WhiteKingsideMask = 1L << BoardHelper.f1 | 1L << BoardHelper.g1;
    public static final long BlackKingsideMask = 1L << BoardHelper.f8 | 1L << BoardHelper.g8;

    public static final long WhiteQueensideMask2 = 1L << BoardHelper.d1 | 1L << BoardHelper.c1;
    public static final long BlackQueensideMask2 = 1L << BoardHelper.d8 | 1L << BoardHelper.c8;

    public static final long WhiteQueensideMask = WhiteQueensideMask2 | 1L << BoardHelper.b1;
    public static final long BlackQueensideMask = BlackQueensideMask2 | 1L << BoardHelper.b8;

    public static final long[] KnightAttacks;
    public static final long[] KingMoves;
    public static final long[] WhitePawnAttacks;
    public static final long[] BlackPawnAttacks;

    /**
     * Java-compatible class to replace out parameter pattern.
     * Changed from readonly struct to sealed class for Java compatibility.
     */
    public static final class SquareIndexResult {
        /**
         * The square index (0-63, may be invalid if isValid is false)
         */
        public final int index;
        
        /**
         * True if the coordinates represent a valid square
         */
        public final boolean isValid;

        /**
         * Creates a SquareIndexResult with the given index and validity flag.
         */
        public SquareIndexResult(int index, boolean isValid) {
            this.index = index;
            this.isValid = isValid;
        }
    }

    static {
        KnightAttacks = new long[64];
        KingMoves = new long[64];
        WhitePawnAttacks = new long[64];
        BlackPawnAttacks = new long[64];

        Direction[] orthoDir = { new Direction(-1, 0), new Direction(0, 1), new Direction(1, 0), new Direction(0, -1) };
        Direction[] diagDir = { new Direction(-1, -1), new Direction(-1, 1), new Direction(1, 1), new Direction(1, -1) };
        Direction[] knightJumps = { new Direction(-2, -1), new Direction(-2, 1), new Direction(-1, 2), new Direction(1, 2), new Direction(2, 1), new Direction(2, -1), new Direction(1, -2), new Direction(-1, -2) };

        for (int y = 0; y < 8; y++) {
            for (int x = 0; x < 8; x++) {
                processSquare(x, y, orthoDir, diagDir, knightJumps);
            }
        }
    }

    private static void processSquare(int x, int y, Direction[] orthoDir, Direction[] diagDir, Direction[] knightJumps) {
        int squareIndex = y * 8 + x;

        for (int dirIndex = 0; dirIndex < 4; dirIndex++) {
            // Orthogonal and diagonal directions
            for (int dst = 1; dst < 8; dst++) {
                int orthoX = x + orthoDir[dirIndex].x * dst;
                int orthoY = y + orthoDir[dirIndex].y * dst;
                int diagX = x + diagDir[dirIndex].x * dst;
                int diagY = y + diagDir[dirIndex].y * dst;

                SquareIndexResult orthoResult = validSquareIndex(orthoX, orthoY);
                if (orthoResult.isValid) {
                    if (dst == 1) {
                        KingMoves[squareIndex] |= 1L << orthoResult.index;
                    }
                }

                SquareIndexResult diagResult = validSquareIndex(diagX, diagY);
                if (diagResult.isValid) {
                    if (dst == 1) {
                        KingMoves[squareIndex] |= 1L << diagResult.index;
                    }
                }
            }

            // Knight jumps
            for (int i = 0; i < knightJumps.length; i++) {
                int knightX = x + knightJumps[i].x;
                int knightY = y + knightJumps[i].y;
                SquareIndexResult knightResult = validSquareIndex(knightX, knightY);
                if (knightResult.isValid) {
                    KnightAttacks[squareIndex] |= 1L << knightResult.index;
                }
            }

            // Pawn attacks
            SquareIndexResult whitePawnRight = validSquareIndex(x + 1, y + 1);
            if (whitePawnRight.isValid) {
                WhitePawnAttacks[squareIndex] |= 1L << whitePawnRight.index;
            }
            SquareIndexResult whitePawnLeft = validSquareIndex(x - 1, y + 1);
            if (whitePawnLeft.isValid) {
                WhitePawnAttacks[squareIndex] |= 1L << whitePawnLeft.index;
            }

            SquareIndexResult blackPawnAttackRight = validSquareIndex(x + 1, y - 1);
            if (blackPawnAttackRight.isValid) {
                BlackPawnAttacks[squareIndex] |= 1L << blackPawnAttackRight.index;
            }
            SquareIndexResult blackPawnAttackLeft = validSquareIndex(x - 1, y - 1);
            if (blackPawnAttackLeft.isValid) {
                BlackPawnAttacks[squareIndex] |= 1L << blackPawnAttackLeft.index;
            }
        }
    }

    // Java-compatible helper method to replace local function with out parameter
    private static SquareIndexResult validSquareIndex(int x, int y) {
        int index = y * 8 + x;
        boolean isValid = x >= 0 && x < 8 && y >= 0 && y < 8;
        return new SquareIndexResult(index, isValid);
    }

}
