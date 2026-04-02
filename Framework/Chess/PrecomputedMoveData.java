package Framework.Chess;

import java.util.ArrayList;
import java.util.List;
import Framework.Chess.Helpers.BoardHelper;

public class PrecomputedMoveData {
    
    public static final long[][] alignMask;
    public static final long[][] dirRayMask;

    // First 4 are orthogonal, last 4 are diagonals (N, S, W, E, NW, SE, NE, SW)
    public static final int[] directionOffsets = { 8, -8, -1, 1, 7, -7, 9, -9 };

    static final Coord[] dirOffsets2D = {
         new Coord(0, 1),
         new Coord(0, -1),
         new Coord(-1, 0),
         new Coord(1, 0),
         new Coord(-1, 1),
         new Coord(1, -1),
         new Coord(1, 1),
         new Coord(-1, -1)
    };

    public static final int[][] numSquaresToEdge;

    public static final byte[][] knightMoves;
    public static final byte[][] kingMoves;

    // Pawn attack directions for white and black (NW, NE; SW SE)
    public static final byte[][] pawnAttackDirections = {
        new byte[] { 4, 6 },
        new byte[] { 7, 5 }
    };

    public static final int[][] pawnAttacksWhite;
    public static final int[][] pawnAttacksBlack;
    public static final int[] directionLookup;

    public static final long[] kingAttackBitboards;
    public static final long[] knightAttackBitboards;
    public static final long[][] pawnAttackBitboards;

    public static final long[] rookMoves;
    public static final long[] bishopMoves;
    public static final long[] queenMoves;

    static {
        pawnAttacksWhite = new int[64][];
        pawnAttacksBlack = new int[64][];
        knightMoves = new byte[64][];
        kingMoves = new byte[64][];
        numSquaresToEdge = new int[64][];

        rookMoves = new long[64];
        bishopMoves = new long[64];
        queenMoves = new long[64];

        int[] allKnightJumps = { 15, 17, -17, -15, 10, -6, 6, -10 };
        knightAttackBitboards = new long[64];
        kingAttackBitboards = new long[64];
        pawnAttackBitboards = new long[64][];

        for (int squareIndex = 0; squareIndex < 64; squareIndex++) {
            int y = squareIndex / 8;
            int x = squareIndex - y * 8;

            int north = 7 - y;
            int south = y;
            int west = x;
            int east = 7 - x;
            numSquaresToEdge[squareIndex] = new int[8];
            numSquaresToEdge[squareIndex][0] = north;
            numSquaresToEdge[squareIndex][1] = south;
            numSquaresToEdge[squareIndex][2] = west;
            numSquaresToEdge[squareIndex][3] = east;
            numSquaresToEdge[squareIndex][4] = Math.min(north, west);
            numSquaresToEdge[squareIndex][5] = Math.min(south, east);
            numSquaresToEdge[squareIndex][6] = Math.min(north, east);
            numSquaresToEdge[squareIndex][7] = Math.min(south, west);

            // Calculate all squares knight can jump to
            List<Byte> legalKnightJumps = new ArrayList<>();
            long knightBitboard = 0;
            for (int knightJumpDelta : allKnightJumps) {
                int knightJumpSquare = squareIndex + knightJumpDelta;
                if (knightJumpSquare >= 0 && knightJumpSquare < 64) {
                    int knightSquareY = knightJumpSquare / 8;
                    int knightSquareX = knightJumpSquare - knightSquareY * 8;
                    int maxCoordMoveDst = Math.max(Math.abs(x - knightSquareX), Math.abs(y - knightSquareY));
                    if (maxCoordMoveDst == 2) {
                        legalKnightJumps.add((byte)knightJumpSquare);
                        knightBitboard |= 1L << knightJumpSquare;
                    }
                }
            }
            knightMoves[squareIndex] = toByteArray(legalKnightJumps);
            knightAttackBitboards[squareIndex] = knightBitboard;

            // Calculate all squares king can move to
            List<Byte> legalKingMoves = new ArrayList<>();
            for (int kingMoveDelta : directionOffsets) {
                int kingMoveSquare = squareIndex + kingMoveDelta;
                if (kingMoveSquare >= 0 && kingMoveSquare < 64) {
                    int kingSquareY = kingMoveSquare / 8;
                    int kingSquareX = kingMoveSquare - kingSquareY * 8;
                    int maxCoordMoveDst = Math.max(Math.abs(x - kingSquareX), Math.abs(y - kingSquareY));
                    if (maxCoordMoveDst == 1) {
                        legalKingMoves.add((byte)kingMoveSquare);
                        kingAttackBitboards[squareIndex] |= 1L << kingMoveSquare;
                    }
                }
            }
            kingMoves[squareIndex] = toByteArray(legalKingMoves);

            // Calculate legal pawn captures
            List<Integer> pawnCapturesWhite = new ArrayList<>();
            List<Integer> pawnCapturesBlack = new ArrayList<>();
            pawnAttackBitboards[squareIndex] = new long[2];
            if (x > 0) {
                if (y < 7) {
                    pawnCapturesWhite.add(squareIndex + 7);
                    pawnAttackBitboards[squareIndex][Board.WhiteIndex] |= 1L << (squareIndex + 7);
                }
                if (y > 0) {
                    pawnCapturesBlack.add(squareIndex - 9);
                    pawnAttackBitboards[squareIndex][Board.BlackIndex] |= 1L << (squareIndex - 9);
                }
            }
            if (x < 7) {
                if (y < 7) {
                    pawnCapturesWhite.add(squareIndex + 9);
                    pawnAttackBitboards[squareIndex][Board.WhiteIndex] |= 1L << (squareIndex + 9);
                }
                if (y > 0) {
                    pawnCapturesBlack.add(squareIndex - 7);
                    pawnAttackBitboards[squareIndex][Board.BlackIndex] |= 1L << (squareIndex - 7);
                }
            }
            pawnAttacksWhite[squareIndex] = toIntArray(pawnCapturesWhite);
            pawnAttacksBlack[squareIndex] = toIntArray(pawnCapturesBlack);

            // Rook moves
            for (int directionIndex = 0; directionIndex < 4; directionIndex++) {
                int currentDirOffset = directionOffsets[directionIndex];
                for (int n = 0; n < numSquaresToEdge[squareIndex][directionIndex]; n++) {
                    int targetSquare = squareIndex + currentDirOffset * (n + 1);
                    rookMoves[squareIndex] |= 1L << targetSquare;
                }
            }
            // Bishop moves
            for (int directionIndex = 4; directionIndex < 8; directionIndex++) {
                int currentDirOffset = directionOffsets[directionIndex];
                for (int n = 0; n < numSquaresToEdge[squareIndex][directionIndex]; n++) {
                    int targetSquare = squareIndex + currentDirOffset * (n + 1);
                    bishopMoves[squareIndex] |= 1L << targetSquare;
                }
            }
            queenMoves[squareIndex] = rookMoves[squareIndex] | bishopMoves[squareIndex];
        }

        directionLookup = new int[127];
        for (int i = 0; i < 127; i++) {
            int offset = i - 63;
            int absOffset = Math.abs(offset);
            int absDir = 1;
            if (absOffset % 9 == 0) {
                absDir = 9;
            } else if (absOffset % 8 == 0) {
                absDir = 8;
            } else if (absOffset % 7 == 0) {
                absDir = 7;
            }
            directionLookup[i] = absDir * (int)Math.signum(offset);
        }

        alignMask = new long[64][64];
        for (int squareA = 0; squareA < 64; squareA++) {
            for (int squareB = 0; squareB < 64; squareB++) {
                Coord cA = BoardHelper.coordFromIndex(squareA);
                Coord cB = BoardHelper.coordFromIndex(squareB);
                Coord delta = cB.subtract(cA);
                Coord dir = new Coord((int)Math.signum(delta.fileIndex), (int)Math.signum(delta.rankIndex));

                for (int i = -8; i < 8; i++) {
                    Coord coord = BoardHelper.coordFromIndex(squareA).add(dir.multiply(i));
                    if (coord.isValidSquare()) {
                        alignMask[squareA][squareB] |= 1L << (BoardHelper.indexFromCoord(coord));
                    }
                }
            }
        }

        dirRayMask = new long[8][64];
        for (int dirIndex = 0; dirIndex < dirOffsets2D.length; dirIndex++) {
            for (int squareIndex = 0; squareIndex < 64; squareIndex++) {
                Coord square = BoardHelper.coordFromIndex(squareIndex);
                for (int i = 0; i < 8; i++) {
                    Coord coord = square.add(dirOffsets2D[dirIndex].multiply(i));
                    if (coord.isValidSquare()) {
                        dirRayMask[dirIndex][squareIndex] |= 1L << (BoardHelper.indexFromCoord(coord));
                    } else {
                        break;
                    }
                }
            }
        }
    }
    
    private static byte[] toByteArray(List<Byte> list) {
        byte[] arr = new byte[list.size()];
        for (int i = 0; i < list.size(); i++) {
            arr[i] = list.get(i);
        }
        return arr;
    }
    
    private static int[] toIntArray(List<Integer> list) {
        int[] arr = new int[list.size()];
        for (int i = 0; i < list.size(); i++) {
            arr[i] = list.get(i);
        }
        return arr;
    }
}
