package Framework.Chess;

import static Framework.Chess.PrecomputedMagics.*;

/**
 * Helper class for magic bitboards.
 * This is a technique where bishop and rook moves are precomputed
 * for any configuration of origin square and blocking pieces.
 */
public class Magic {
    
    // Rook and bishop mask bitboards for each origin square.
    // A mask is simply the legal moves available to the piece from the origin square
    // (on an empty board), except that the moves stop 1 square before the edge of the board.
    public static final long[] RookMask;
    public static final long[] BishopMask;

    public static final long[][] RookAttacks;
    public static final long[][] BishopAttacks;

    public static long getSliderAttacks(int square, long blockers, boolean ortho) {
        return ortho ? getRookAttacks(square, blockers) : getBishopAttacks(square, blockers);
    }

    public static long getRookAttacks(int square, long blockers) {
        long key = ((blockers & RookMask[square]) * RookMagics[square]) >>> RookShifts[square];
        return RookAttacks[square][(int)key];
    }

    public static long getBishopAttacks(int square, long blockers) {
        long key = ((blockers & BishopMask[square]) * BishopMagics[square]) >>> BishopShifts[square];
        return BishopAttacks[square][(int)key];
    }

    static {
        RookMask = new long[64];
        BishopMask = new long[64];

        for (int squareIndex = 0; squareIndex < 64; squareIndex++) {
            RookMask[squareIndex] = MagicHelper.createMovementMask(squareIndex, true);
            BishopMask[squareIndex] = MagicHelper.createMovementMask(squareIndex, false);
        }

        RookAttacks = new long[64][];
        BishopAttacks = new long[64][];

        for (int i = 0; i < 64; i++) {
            RookAttacks[i] = createTable(i, true, RookMagics[i], RookShifts[i]);
            BishopAttacks[i] = createTable(i, false, BishopMagics[i], BishopShifts[i]);
        }
    }

    private static long[] createTable(int square, boolean rook, long magic, int leftShift) {
        int numBits = 64 - leftShift;
        int lookupSize = 1 << numBits;
        long[] table = new long[lookupSize];

        long movementMask = MagicHelper.createMovementMask(square, rook);
        long[] blockerPatterns = MagicHelper.createAllBlockerBitboards(movementMask);

        for (long pattern : blockerPatterns) {
            long index = (pattern * magic) >>> leftShift;
            long moves = MagicHelper.legalMoveBitboardFromBlockers(square, pattern, rook);
            table[(int)index] = moves;
        }

        return table;
    }

}
