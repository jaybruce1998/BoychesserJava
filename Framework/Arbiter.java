package Framework;

import Framework.Chess.Board;
import Framework.Chess.MoveGenerator;
import Framework.Chess.Move;
import Framework.Chess.Helpers.BoardHelper;
import Framework.Chess.GameResult;

public class Arbiter {
    
    public static GameResult getGameState(Board board) {
        MoveGenerator moveGenerator = new MoveGenerator();
        Move[] moves = moveGenerator.generateMoves(board);

        // Look for mate/stalemate
        if (moves.length == 0) {
            if (moveGenerator.inCheck()) {
                return board.isWhiteToMove ? GameResult.WhiteIsMated : GameResult.BlackIsMated;
            }
            return GameResult.Stalemate;
        }

        // Fifty move rule
        if (board.currentGameState.fiftyMoveCounter >= 100) {
            return GameResult.FiftyMoveRule;
        }

        // Threefold repetition
        int repCount = 0;
        long currentKey = board.currentGameState.zobristKey;
        for (int i = 0; i < board.repetitionPositionHistory.size(); i++) {
            if (board.repetitionPositionHistory.get(i) == currentKey) {
                repCount++;
            }
        }
        if (repCount >= 3) {
            return GameResult.Repetition;
        }

        // Look for insufficient material
        if (insufficientMaterial(board)) {
            return GameResult.InsufficientMaterial;
        }
        return GameResult.InProgress;
    }

    // Test for insufficient material
    public static boolean insufficientMaterial(Board board) {
        // Can't have insufficient material with pawns on the board
        if (board.pawns[Board.WhiteIndex].getCount() > 0 || board.pawns[Board.BlackIndex].getCount() > 0) {
            return false;
        }

        // Can't have insufficient material with queens/rooks on the board
        if (board.friendlyOrthogonalSliders != 0 || board.enemyOrthogonalSliders != 0) {
            return false;
        }

        // If no pawns, queens, or rooks on the board, then consider knight and bishop cases
        int numWhiteBishops = board.bishops[Board.WhiteIndex].getCount();
        int numBlackBishops = board.bishops[Board.BlackIndex].getCount();
        int numWhiteKnights = board.knights[Board.WhiteIndex].getCount();
        int numBlackKnights = board.knights[Board.BlackIndex].getCount();
        int numWhiteMinors = numWhiteBishops + numWhiteKnights;
        int numBlackMinors = numBlackBishops + numBlackKnights;
        int numMinors = numWhiteMinors + numBlackMinors;

        // Lone kings or King vs King + single minor: is insufficient
        if (numMinors <= 1) {
            return true;
        }

        // Bishop vs bishop: is insufficient when bishops are same colour complex
        if (numMinors == 2 && numWhiteBishops == 1 && numBlackBishops == 1) {
            boolean whiteBishopIsLightSquare = BoardHelper.lightSquare(board.bishops[Board.WhiteIndex].get(0));
            boolean blackBishopIsLightSquare = BoardHelper.lightSquare(board.bishops[Board.BlackIndex].get(0));
            return whiteBishopIsLightSquare == blackBishopIsLightSquare;
        }

        return false;
    }
}
