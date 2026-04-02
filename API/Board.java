package API;

import Framework.Chess.Helpers.MoveGen;
import Framework.Chess.*;
import Framework.Chess.RepetitionTable;
import java.util.ArrayList;
import java.util.List;

/**
 * API Board class - wraps the internal chess board for bot interaction.
 */
public final class Board {
    final Framework.Chess.Board board;
    final MoveGen moveGen;
    final RepetitionTable repetitionTable;

    final PieceList[] allPieceLists;
    final PieceList[] validPieceLists;

    final Move[] movesDest;
    Move[] cachedLegalMoves;
    boolean hasCachedMoves;
    Move[] cachedLegalCaptureMoves;
    boolean hasCachedCaptureMoves;
    boolean hasCachedMoveCount;
    int cachedMoveCount;
    int depth;

    public Board(Framework.Chess.Board boardSource) {
        board = new Framework.Chess.Board();
        board.loadPosition(boardSource.startPositionInfo);
        repetitionTable = new RepetitionTable();

        for (int i = 0; i < boardSource.allGameMoves.size(); i++) {
            Framework.Chess.Move move = boardSource.allGameMoves.get(i);
            board.makeMove(move, false);
        }

        moveGen = new MoveGen();
        cachedLegalMoves = new Move[0];
        cachedLegalCaptureMoves = new Move[0];
        movesDest = new Move[MoveGen.MaxMoves];

        List<PieceList> validPieceListsTemp = new ArrayList<>();
        allPieceLists = new PieceList[board.pieceLists.length];
        for (int i = 0; i < board.pieceLists.length; i++) {
            if (board.pieceLists[i] != null) {
                allPieceLists[i] = new PieceList(board.pieceLists[i], this, i);
                validPieceListsTemp.add(allPieceLists[i]);
            }
        }
        this.validPieceLists = validPieceListsTemp.toArray(new PieceList[0]);

        repetitionTable.init(board);
    }

    public void makeMove(Move move) {
        if (!move.isNull()) {
            onPositionChanged();
            board.makeMove(new Framework.Chess.Move(move.rawValue()), true);
            repetitionTable.push(zobristKey(), move.isCapture() || move.movePieceType() == PieceType.Pawn);
            depth++;
        }
    }

    public void undoMove(Move move) {
        if (!move.isNull()) {
            repetitionTable.tryPop();
            board.undoMove(new Framework.Chess.Move(move.rawValue()), true);
            onPositionChanged();
            depth--;
        }
    }

    public boolean trySkipTurn() {
        if (isInCheck()) {
            return false;
        }
        board.makeNullMove();
        onPositionChanged();
        return true;
    }

    public void forceSkipTurn() {
        board.makeNullMove();
        onPositionChanged();
    }

    public void undoSkipTurn() {
        board.unmakeNullMove();
        onPositionChanged();
    }

    public Move[] getLegalMoves() {
        return getLegalMoves(false);
    }

    public Move[] getLegalMoves(boolean capturesOnly) {
        if (capturesOnly) {
            return getLegalCaptureMoves();
        }

        if (!hasCachedMoves) {
            Move[] moveArray = new Move[256];
            int moveCount = moveGen.generateMoves(moveArray, board, true);
            cachedLegalMoves = new Move[moveCount];
            System.arraycopy(moveArray, 0, cachedLegalMoves, 0, moveCount);
            hasCachedMoves = true;
            hasCachedMoveCount = true;
            cachedMoveCount = moveCount;
        }

        return cachedLegalMoves;
    }

    public int getLegalMovesNonAlloc(Move[] moveList) {
        return getLegalMovesNonAlloc(moveList, false);
    }

    public int getLegalMovesNonAlloc(Move[] moveList, boolean capturesOnly) {
        boolean includeQuietMoves = !capturesOnly;
        int moveCount = moveGen.generateMoves(moveList, board, includeQuietMoves);

        if (!capturesOnly) {
            hasCachedMoveCount = true;
            cachedMoveCount = moveCount;
        }
        return moveCount;
    }

    Move[] getLegalCaptureMoves() {
        if (!hasCachedCaptureMoves) {
            Move[] moveArray = new Move[256];
            int moveCount = moveGen.generateMoves(moveArray, board, false);
            cachedLegalCaptureMoves = new Move[moveCount];
            System.arraycopy(moveArray, 0, cachedLegalCaptureMoves, 0, moveCount);
            hasCachedCaptureMoves = true;
        }
        return cachedLegalCaptureMoves;
    }

    public boolean isInCheck() {
        return moveGen.isInitialized() ? moveGen.inCheck() : board.isInCheck();
    }

    public boolean isInStalemate() {
        return !isInCheck() && hasZeroLegalMoves();
    }

    public boolean isRepeatedPosition() {
        return depth > 0 && repetitionTable.contains(board.zobristKey());
    }

    public Square getKingSquare(boolean white) {
        int colIndex = white ? Framework.Chess.Board.WhiteIndex : Framework.Chess.Board.BlackIndex;
        return new Square(board.kingSquare[colIndex]);
    }

    public Piece getPiece(Square square) {
        int p = board.square[square.index];
        boolean white = PieceHelper.isWhite(p);
        return new Piece(PieceType.values()[PieceHelper.pieceType(p)], white);
    }

    public long getPieceBitboard(PieceType pieceType, boolean white) {
        return board.pieceBitboards[PieceHelper.makePiece(pieceType.ordinal(), white)];
    }

    public long allPiecesBitboard() {
        return board.allPiecesBitboard;
    }

    public boolean isWhiteToMove() {
        return board.isWhiteToMove;
    }

    public int plyCount() {
        return board.plyCount;
    }

    public PieceList getPieceList(PieceType pieceType, boolean white) {
        int pieceIndex = PieceHelper.makePiece(pieceType.ordinal(), white);
        return allPieceLists[pieceIndex];
    }

    public long zobristKey() {
        return board.zobristKey();
    }

    void onPositionChanged() {
        moveGen.notifyPositionChanged();
        hasCachedMoves = false;
        hasCachedCaptureMoves = false;
        hasCachedMoveCount = false;
    }

    boolean hasZeroLegalMoves() {
        if (hasCachedMoveCount) {
            return cachedMoveCount == 0;
        }
        return moveGen.noLegalMovesInPosition(board);
    }
}
