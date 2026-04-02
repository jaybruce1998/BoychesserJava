package Framework.Chess.Helpers;

import Framework.Chess.Move;

/**
 * Helper class for converting between various move representations:
 * UCI: move represented by string, e.g. "e2e4"
 * Move: internal move representation
 */
public class MoveUtility {
    
    // Get name of move in UCI format
    // Examples: "e2e4", "e7e8q"
    public static String getMoveNameUCI(Move move) {
        if (move.isNull()) {
            return "Null";
        }
        String startSquareName = BoardHelper.squareNameFromIndex(move.startSquareIndex());
        String endSquareName = BoardHelper.squareNameFromIndex(move.targetSquareIndex());
        String moveName = startSquareName + endSquareName;
        if (move.isPromotion()) {
            switch (move.moveFlag()) {
                case Move.PromoteToRookFlag:
                    moveName += "r";
                    break;
                case Move.PromoteToKnightFlag:
                    moveName += "n";
                    break;
                case Move.PromoteToBishopFlag:
                    moveName += "b";
                    break;
                case Move.PromoteToQueenFlag:
                    moveName += "q";
                    break;
            }
        }
        return moveName;
    }
}
