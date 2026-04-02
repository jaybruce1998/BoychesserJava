package Framework.Chess;

public class BitBoardUtility {

    /**
     * Helper class to return both index and modified bitboard.
     */
    public static final class PopLSBResult {
        public final int index;
        public final long bitboard;

        public PopLSBResult(int index, long bitboard) {
            this.index = index;
            this.bitboard = bitboard;
        }
    }
    
    // Java translation note: Use Long.numberOfTrailingZeros() instead of BitOperations.TrailingZeroCount()
    // Returns both the index of the LSB AND the bitboard with that bit cleared.
    public static PopLSBResult popLSB(long b) {
        int i = Long.numberOfTrailingZeros(b);
        long modified = b & (b - 1);
        return new PopLSBResult(i, modified);
    }

    // Java translation note: Use Long.bitCount() instead of BitOperations.PopCount()
    public static int popCount(long x) {
        return Long.bitCount(x);
    }

    // Java translation note: Returns the modified bitboard instead of using ref parameter
    public static long setSquare(long bitboard, int squareIndex) {
        return bitboard | (1L << squareIndex);
    }

    // Java translation note: Returns the modified bitboard instead of using ref parameter
    public static long clearSquare(long bitboard, int squareIndex) {
        return bitboard & ~(1L << squareIndex);
    }

    // Java translation note: Returns the modified bitboard instead of using ref parameter
    public static long toggleSquare(long bitboard, int squareIndex) {
        return bitboard ^ (1L << squareIndex);
    }

    // Java translation note: Returns the modified bitboard instead of using ref parameter
    public static long toggleSquares(long bitboard, int squareA, int squareB) {
        return bitboard ^ (1L << squareA | 1L << squareB);
    }

    public static boolean containsSquare(long bitboard, int square) {
        return ((bitboard >>> square) & 1) != 0;
    }

    public static long pawnAttacks(long pawnBitboard, boolean isWhite) {
        // Pawn attacks are calculated like so: (example given with white to move)

        // The first half of the attacks are calculated by shifting all pawns north-east: northEastAttacks = pawnBitboard << 9
        // Note that pawns on the h file will be wrapped around to the a file, so then mask out the a file: northEastAttacks &= notAFile
        // (Any pawns that were originally on the a file will have been shifted to the b file, so a file should be empty).

        // The other half of the attacks are calculated by shifting all pawns north-west. This time the h file must be masked out.
        // Combine the two halves to get a bitboard with all the pawn attacks: northEastAttacks | northWestAttacks

        if (isWhite) {
            return ((pawnBitboard << 9) & Bits.NotAFile) | ((pawnBitboard << 7) & Bits.NotHFile);
        }

        return ((pawnBitboard >>> 7) & Bits.NotAFile) | ((pawnBitboard >>> 9) & Bits.NotHFile);
    }

    public static long shift(long bitboard, int numSquaresToShift) {
        if (numSquaresToShift > 0) {
            return bitboard << numSquaresToShift;
        } else {
            return bitboard >>> -numSquaresToShift;
        }
    }

}
