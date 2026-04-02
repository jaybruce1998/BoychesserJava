package Framework.Chess;

import Framework.Chess.Helpers.BoardHelper;

public class MagicHelper {
    
    // Java translation note: Replace the bit counting loop below with Long.bitCount(movementMask)
    public static long[] createAllBlockerBitboards(long movementMask) {
        // Count set bits in movement mask to determine array sizes
        int numBits = 0;
        long tempMask = movementMask;
        while (tempMask != 0) {
            numBits++;
            tempMask &= tempMask - 1;  // Clear lowest set bit
        }

        // Maximum 64 bits in a long, create array to store indices
        int[] moveSquareIndices = new int[numBits];
        int index = 0;
        for (int i = 0; i < 64; i++) {
            if (((movementMask >>> i) & 1) == 1) {
                moveSquareIndices[index] = i;
                index++;
            }
        }

        // Calculate total number of different bitboards (one for each possible arrangement of pieces)
        int numPatterns = 1 << numBits; // 2^n
        long[] blockerBitboards = new long[numPatterns];

        // Create all bitboards
        for (int patternIndex = 0; patternIndex < numPatterns; patternIndex++) {
            for (int bitIndex = 0; bitIndex < numBits; bitIndex++) {
                int bit = (patternIndex >> bitIndex) & 1;
                blockerBitboards[patternIndex] |= (long)bit << moveSquareIndices[bitIndex];
            }
        }

        return blockerBitboards;
    }

    public static long createMovementMask(int squareIndex, boolean ortho) {
        long mask = 0;
        Coord[] directions = ortho ? BoardHelper.RookDirections : BoardHelper.BishopDirections;
        Coord startCoord = new Coord(squareIndex);

        for (Coord dir : directions) {
            for (int dst = 1; dst < 8; dst++) {
                Coord coord = startCoord.add(dir.multiply(dst));
                Coord nextCoord = startCoord.add(dir.multiply(dst + 1));

                if (nextCoord.isValidSquare()) {
                    mask = BitBoardUtility.setSquare(mask, coord.squareIndex());
                } else { break; }
            }
        }
        return mask;
    }

    public static long legalMoveBitboardFromBlockers(int startSquare, long blockerBitboard, boolean ortho) {
        long bitboard = 0;

        Coord[] directions = ortho ? BoardHelper.RookDirections : BoardHelper.BishopDirections;
        Coord startCoord = new Coord(startSquare);

        for (Coord dir : directions) {
            for (int dst = 1; dst < 8; dst++) {
                Coord coord = startCoord.add(dir.multiply(dst));

                if (coord.isValidSquare()) {
                    bitboard = BitBoardUtility.setSquare(bitboard, coord.squareIndex());
                    if (BitBoardUtility.containsSquare(blockerBitboard, coord.squareIndex())) {
                        break;
                    }
                } else { break; }
            }
        }

        return bitboard;
    }
}
