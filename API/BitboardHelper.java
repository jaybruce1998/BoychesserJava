package API;

import Framework.Chess.BitBoardUtility;
import Framework.Chess.Bits;
import Framework.Chess.Magic;
import Framework.Chess.PrecomputedMagics;
import Framework.Chess.Move;

/**
 * Helper class for working with bitboards.
 */
public class BitboardHelper {

    public static long setSquare(long bitboard, Square square) {
        return bitboard | (1L << square.index);
    }

    public static long clearSquare(long bitboard, Square square) {
        return bitboard & ~(1L << square.index);
    }

    public static long toggleSquare(long bitboard, Square square) {
        return bitboard ^ (1L << square.index);
    }

    public static boolean squareIsSet(long bitboard, Square square) {
        return ((bitboard >>> square.index) & 1) != 0;
    }

    public static final class LSBResult {
        public final int index;
        public final long bitboard;

        public LSBResult(int index, long bitboard) {
            this.index = index;
            this.bitboard = bitboard;
        }
    }

    public static LSBResult clearAndGetIndexOfLSB(long bitboard) {
        BitBoardUtility.PopLSBResult result = BitBoardUtility.popLSB(bitboard);
        return new LSBResult(result.index, result.bitboard);
    }

    public static int getNumberOfSetBits(long bitboard) {
        return BitBoardUtility.popCount(bitboard);
    }

    public static long getPieceAttacks(PieceType pieceType, Square square, Board board, boolean isWhite) {
        return getPieceAttacks(pieceType, square, board.allPiecesBitboard(), isWhite);
    }

    public static long getPieceAttacks(PieceType pieceType, Square square, long blockers, boolean isWhite) {
        switch (pieceType) {
            case Pawn:
                return getPawnAttacks(square, isWhite);
            case Knight:
                return getKnightAttacks(square);
            case Bishop:
                return getBishopAttacks(square, blockers);
            case Rook:
                return getRookAttacks(square, blockers);
            case Queen:
                return getQueenAttacks(square, blockers);
            case King:
                return getKingAttacks(square);
            default:
                return 0;
        }
    }

    public static long getSliderAttacks(PieceType pieceType, Square square, Board board) {
        return getSliderAttacks(pieceType, square, board.allPiecesBitboard());
    }

    public static long getSliderAttacks(PieceType pieceType, Square square, long blockers) {
        switch (pieceType) {
            case Rook:
                return getRookAttacks(square, blockers);
            case Bishop:
                return getBishopAttacks(square, blockers);
            case Queen:
                return getQueenAttacks(square, blockers);
            default:
                return 0;
        }
    }

    public static long getKnightAttacks(Square square) {
        return Bits.KnightAttacks[square.index];
    }

    public static long getKingAttacks(Square square) {
        return Bits.KingMoves[square.index];
    }

    public static long getPawnAttacks(Square square, boolean isWhite) {
        return isWhite ? Bits.WhitePawnAttacks[square.index] : Bits.BlackPawnAttacks[square.index];
    }

    private static long getRookAttacks(Square square, long blockers) {
        long mask = Magic.RookMask[square.index];
        long magic = PrecomputedMagics.RookMagics[square.index];
        int shift = PrecomputedMagics.RookShifts[square.index];
        long key = ((blockers & mask) * magic) >>> shift;
        return Magic.RookAttacks[square.index][(int)key];
    }

    private static long getBishopAttacks(Square square, long blockers) {
        long mask = Magic.BishopMask[square.index];
        long magic = PrecomputedMagics.BishopMagics[square.index];
        int shift = PrecomputedMagics.BishopShifts[square.index];
        long key = ((blockers & mask) * magic) >>> shift;
        return Magic.BishopAttacks[square.index][(int)key];
    }

    private static long getQueenAttacks(Square square, long blockers) {
        return getRookAttacks(square, blockers) | getBishopAttacks(square, blockers);
    }
}
