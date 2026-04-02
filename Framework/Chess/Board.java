package Framework.Chess;

import java.util.*;
import Framework.Chess.Helpers.BoardHelper;
import Framework.Chess.Helpers.FenUtility;

/**
 * Represents the current state of the board during a game.
 * The state includes things such as: positions of all pieces, side to move,
 * castling rights, en-passant square, etc.
 */
public final class Board {

    public long zobristKey() {
        return currentGameState.zobristKey;
    }
    
    public static final int WhiteIndex = 0;
    public static final int BlackIndex = 1;

    // Side to move info
    public boolean isWhiteToMove;
    
    public int moveColour() {
        return isWhiteToMove ? PieceHelper.White : PieceHelper.Black;
    }
    
    public int opponentColour() {
        return isWhiteToMove ? PieceHelper.Black : PieceHelper.White;
    }
    
    public int moveColourIndex() {
        return isWhiteToMove ? WhiteIndex : BlackIndex;
    }
    
    public int opponentColourIndex() {
        return isWhiteToMove ? BlackIndex : WhiteIndex;
    }

    // Stores piece code for each square on the board
    public int[] square;

    // Piece lists
    public PieceList[] rooks;
    public PieceList[] bishops;
    public PieceList[] queens;
    public PieceList[] knights;
    public PieceList[] pawns;
    public PieceList[] kings;
    public PieceList[] pieceLists;
    
    // Square index of white and black king
    public int[] kingSquare;

    // --- Bitboards ---
    public long[] pieceBitboards;
    public long[] colourBitboards;
    public long allPiecesBitboard;
    public long friendlyOrthogonalSliders;
    public long friendlyDiagonalSliders;
    public long enemyOrthogonalSliders;
    public long enemyDiagonalSliders;

    // Total plies (half-moves) played in game
    public int plyCount;

    // List of (hashed) positions since last pawn move or capture
    public Stack<Long> repetitionPositionHistory;
    public Stack<String> repetitionPositionHistoryFen;

    Stack<GameState> gameStateHistory;
    public GameState currentGameState;

    public List<Move> allGameMoves;
    
    public String gameStartFen() {
        return startPositionInfo.fen;
    }
    
    public FenUtility.PositionInfo startPositionInfo;

    // piece count excluding pawns and kings
    public int totalPieceCountWithoutPawnsAndKings;
    boolean cachedInCheckValue;
    boolean hasCachedInCheckValue;

    public Board() {
        // Default constructor
    }

    public Board(Board source) {
        if (source != null) {
            loadPosition(source.startPositionInfo);
            for (int i = 0; i < source.allGameMoves.size(); i++) {
                makeMove(source.allGameMoves.get(i), false);
            }
        }
    }

    // Is current player in check?
    public boolean isInCheck() {
        if (hasCachedInCheckValue) {
            return cachedInCheckValue;
        }
        cachedInCheckValue = calculateInCheckState();
        hasCachedInCheckValue = true;
        return cachedInCheckValue;
    }

    // Update piece lists / bitboards based on given move info
    void movePiece(int piece, int startSquare, int targetSquare) {
        pieceBitboards[piece] = BitBoardUtility.toggleSquares(pieceBitboards[piece], startSquare, targetSquare);
        colourBitboards[moveColourIndex()] = BitBoardUtility.toggleSquares(colourBitboards[moveColourIndex()], startSquare, targetSquare);
        pieceLists[piece].movePiece(startSquare, targetSquare);
        square[startSquare] = PieceHelper.None;
        square[targetSquare] = piece;
    }

    // Make a move on the board
    public void makeMove(Move move, boolean inSearch) {
        // Get info about move
        int startSquare = move.startSquareIndex();
        int targetSquare = move.targetSquareIndex();
        int moveFlag = move.moveFlag();
        boolean isPromotion = move.isPromotion();
        boolean isEnPassant = moveFlag == Move.EnPassantCaptureFlag;

        int movedPiece = square[startSquare];
        int movedPieceType = PieceHelper.pieceType(movedPiece);
        int capturedPiece = isEnPassant ? PieceHelper.makePiece(PieceHelper.Pawn, opponentColour()) : square[targetSquare];
        int capturedPieceType = PieceHelper.pieceType(capturedPiece);

        int prevCastleState = currentGameState.castlingRights;
        int prevEnPassantFile = currentGameState.enPassantFile;
        long newZobristKey = currentGameState.zobristKey;
        int newCastlingRights = currentGameState.castlingRights;
        int newEnPassantFile = 0;

        // Update bitboard of moved piece
        movePiece(movedPiece, startSquare, targetSquare);

        // Handle captures
        if (capturedPieceType != PieceHelper.None) {
            int captureSquare = targetSquare;
            if (isEnPassant) {
                captureSquare = targetSquare + (isWhiteToMove ? -8 : 8);
                square[captureSquare] = PieceHelper.None;
            }
            if (capturedPieceType != PieceHelper.Pawn) {
                totalPieceCountWithoutPawnsAndKings--;
            }
            pieceLists[capturedPiece].removePieceAtSquare(captureSquare);
            pieceBitboards[capturedPiece] = BitBoardUtility.toggleSquare(pieceBitboards[capturedPiece], captureSquare);
            colourBitboards[opponentColourIndex()] = BitBoardUtility.toggleSquare(colourBitboards[opponentColourIndex()], captureSquare);
            newZobristKey ^= Zobrist.piecesArray[capturedPiece][captureSquare];
        }

        // Handle king
        if (movedPieceType == PieceHelper.King) {
            kingSquare[moveColourIndex()] = targetSquare;
            newCastlingRights &= (isWhiteToMove) ? 0b1100 : 0b0011;

            // Handle castling
            if (moveFlag == Move.CastleFlag) {
                int rookPiece = PieceHelper.makePiece(PieceHelper.Rook, moveColour());
                boolean kingside = targetSquare == BoardHelper.g1 || targetSquare == BoardHelper.g8;
                int castlingRookFromIndex = (kingside) ? targetSquare + 1 : targetSquare - 2;
                int castlingRookToIndex = (kingside) ? targetSquare - 1 : targetSquare + 1;

                pieceBitboards[rookPiece] = BitBoardUtility.toggleSquares(pieceBitboards[rookPiece], castlingRookFromIndex, castlingRookToIndex);
                colourBitboards[moveColourIndex()] = BitBoardUtility.toggleSquares(colourBitboards[moveColourIndex()], castlingRookFromIndex, castlingRookToIndex);
                pieceLists[rookPiece].movePiece(castlingRookFromIndex, castlingRookToIndex);
                square[castlingRookFromIndex] = PieceHelper.None;
                square[castlingRookToIndex] = PieceHelper.Rook | moveColour();

                newZobristKey ^= Zobrist.piecesArray[rookPiece][castlingRookFromIndex];
                newZobristKey ^= Zobrist.piecesArray[rookPiece][castlingRookToIndex];
            }
        }

        // Handle promotion
        if (isPromotion) {
            totalPieceCountWithoutPawnsAndKings++;
            int promotionPieceType;
            switch (moveFlag) {
                case Move.PromoteToQueenFlag:
                    promotionPieceType = PieceHelper.Queen;
                    break;
                case Move.PromoteToRookFlag:
                    promotionPieceType = PieceHelper.Rook;
                    break;
                case Move.PromoteToKnightFlag:
                    promotionPieceType = PieceHelper.Knight;
                    break;
                case Move.PromoteToBishopFlag:
                    promotionPieceType = PieceHelper.Bishop;
                    break;
                default:
                    promotionPieceType = 0;
                    break;
            }
            int promotionPiece = PieceHelper.makePiece(promotionPieceType, moveColour());
            pieceBitboards[movedPiece] = BitBoardUtility.toggleSquare(pieceBitboards[movedPiece], targetSquare);
            pieceBitboards[promotionPiece] = BitBoardUtility.toggleSquare(pieceBitboards[promotionPiece], targetSquare);
            pieceLists[movedPiece].removePieceAtSquare(targetSquare);
            pieceLists[promotionPiece].addPieceAtSquare(targetSquare);
            square[targetSquare] = promotionPiece;
        }

        // Pawn has moved two forwards
        if (moveFlag == Move.PawnTwoUpFlag) {
            int file = BoardHelper.fileIndex(startSquare) + 1;
            newEnPassantFile = file;
            newZobristKey ^= Zobrist.enPassantFile[file];
        }

        // Update castling rights
        if (prevCastleState != 0) {
            if (targetSquare == BoardHelper.h1 || startSquare == BoardHelper.h1) {
                newCastlingRights &= GameState.ClearWhiteKingsideMask;
            } else if (targetSquare == BoardHelper.a1 || startSquare == BoardHelper.a1) {
                newCastlingRights &= GameState.ClearWhiteQueensideMask;
            }
            if (targetSquare == BoardHelper.h8 || startSquare == BoardHelper.h8) {
                newCastlingRights &= GameState.ClearBlackKingsideMask;
            } else if (targetSquare == BoardHelper.a8 || startSquare == BoardHelper.a8) {
                newCastlingRights &= GameState.ClearBlackQueensideMask;
            }
        }

        // Update zobrist key
        newZobristKey ^= Zobrist.sideToMove;
        newZobristKey ^= Zobrist.piecesArray[movedPiece][startSquare];
        newZobristKey ^= Zobrist.piecesArray[square[targetSquare]][targetSquare];
        newZobristKey ^= Zobrist.enPassantFile[prevEnPassantFile];

        if (newCastlingRights != prevCastleState) {
            newZobristKey ^= Zobrist.castlingRights[prevCastleState];
            newZobristKey ^= Zobrist.castlingRights[newCastlingRights];
        }

        // Change side to move
        isWhiteToMove = !isWhiteToMove;
        plyCount++;
        int newFiftyMoveCounter = currentGameState.fiftyMoveCounter + 1;

        // Update extra bitboards
        allPiecesBitboard = colourBitboards[WhiteIndex] | colourBitboards[BlackIndex];
        updateSliderBitboards();

        // Pawn moves and captures reset the fifty move counter
        if (movedPieceType == PieceHelper.Pawn || capturedPieceType != PieceHelper.None) {
            if (!inSearch) {
                repetitionPositionHistory.clear();
                repetitionPositionHistoryFen.clear();
            }
            newFiftyMoveCounter = 0;
        }

        GameState newState = new GameState(capturedPieceType, newEnPassantFile, newCastlingRights, newFiftyMoveCounter, newZobristKey);
        gameStateHistory.push(newState);
        currentGameState = newState;
        hasCachedInCheckValue = false;

        if (!inSearch) {
            repetitionPositionHistory.push(newState.zobristKey);
            repetitionPositionHistoryFen.push(FenUtility.currentFen(this));
            allGameMoves.add(move);
        }
    }

    // Undo a move previously made on the board
    public void undoMove(Move move, boolean inSearch) {
        // Swap colour to move
        isWhiteToMove = !isWhiteToMove;
        boolean undoingWhiteMove = isWhiteToMove;

        int movedFrom = move.startSquareIndex();
        int movedTo = move.targetSquareIndex();
        int moveFlag = move.moveFlag();

        boolean undoingEnPassant = moveFlag == Move.EnPassantCaptureFlag;
        boolean undoingPromotion = move.isPromotion();
        boolean undoingCapture = currentGameState.capturedPieceType != PieceHelper.None;

        int movedPiece = undoingPromotion ? PieceHelper.makePiece(PieceHelper.Pawn, moveColour()) : square[movedTo];
        int movedPieceType = PieceHelper.pieceType(movedPiece);
        int capturedPieceType = currentGameState.capturedPieceType;

        if (undoingPromotion) {
            int promotedPiece = square[movedTo];
            int pawnPiece = PieceHelper.makePiece(PieceHelper.Pawn, moveColour());
            totalPieceCountWithoutPawnsAndKings--;
            pieceLists[promotedPiece].removePieceAtSquare(movedTo);
            pieceLists[movedPiece].addPieceAtSquare(movedTo);
            pieceBitboards[promotedPiece] = BitBoardUtility.toggleSquare(pieceBitboards[promotedPiece], movedTo);
            pieceBitboards[pawnPiece] = BitBoardUtility.toggleSquare(pieceBitboards[pawnPiece], movedTo);
        }

        movePiece(movedPiece, movedTo, movedFrom);

        // Undo capture
        if (undoingCapture) {
            int captureSquare = movedTo;
            int capturedPiece = PieceHelper.makePiece(capturedPieceType, opponentColour());
            if (undoingEnPassant) {
                captureSquare = movedTo + ((undoingWhiteMove) ? -8 : 8);
            }
            if (capturedPieceType != PieceHelper.Pawn) {
                totalPieceCountWithoutPawnsAndKings++;
            }
            pieceBitboards[capturedPiece] = BitBoardUtility.toggleSquare(pieceBitboards[capturedPiece], captureSquare);
            colourBitboards[opponentColourIndex()] = BitBoardUtility.toggleSquare(colourBitboards[opponentColourIndex()], captureSquare);
            pieceLists[capturedPiece].addPieceAtSquare(captureSquare);
            square[captureSquare] = capturedPiece;
        }

        // Update king
        if (movedPieceType == PieceHelper.King) {
            kingSquare[moveColourIndex()] = movedFrom;
            if (moveFlag == Move.CastleFlag) {
                int rookPiece = PieceHelper.makePiece(PieceHelper.Rook, moveColour());
                boolean kingside = movedTo == BoardHelper.g1 || movedTo == BoardHelper.g8;
                int rookSquareBeforeCastling = kingside ? movedTo + 1 : movedTo - 2;
                int rookSquareAfterCastling = kingside ? movedTo - 1 : movedTo + 1;
                pieceBitboards[rookPiece] = BitBoardUtility.toggleSquares(pieceBitboards[rookPiece], rookSquareAfterCastling, rookSquareBeforeCastling);
                colourBitboards[moveColourIndex()] = BitBoardUtility.toggleSquares(colourBitboards[moveColourIndex()], rookSquareAfterCastling, rookSquareBeforeCastling);
                square[rookSquareAfterCastling] = PieceHelper.None;
                square[rookSquareBeforeCastling] = rookPiece;
                pieceLists[rookPiece].movePiece(rookSquareAfterCastling, rookSquareBeforeCastling);
            }
        }

        allPiecesBitboard = colourBitboards[WhiteIndex] | colourBitboards[BlackIndex];
        updateSliderBitboards();

        if (!inSearch && !repetitionPositionHistory.isEmpty()) {
            repetitionPositionHistory.pop();
            repetitionPositionHistoryFen.pop();
        }
        if (!inSearch) {
            allGameMoves.remove(allGameMoves.size() - 1);
        }

        gameStateHistory.pop();
        currentGameState = gameStateHistory.peek();
        plyCount--;
        hasCachedInCheckValue = false;
    }

    // Switch side to play without making a move
    public void makeNullMove() {
        isWhiteToMove = !isWhiteToMove;
        plyCount++;
        long newZobristKey = currentGameState.zobristKey;
        newZobristKey ^= Zobrist.sideToMove;
        newZobristKey ^= Zobrist.enPassantFile[currentGameState.enPassantFile];
        GameState newState = new GameState(PieceHelper.None, 0, currentGameState.castlingRights, currentGameState.fiftyMoveCounter + 1, newZobristKey);
        currentGameState = newState;
        gameStateHistory.push(currentGameState);
        updateSliderBitboards();
        hasCachedInCheckValue = true;
        cachedInCheckValue = false;
    }

    public void unmakeNullMove() {
        isWhiteToMove = !isWhiteToMove;
        plyCount--;
        gameStateHistory.pop();
        currentGameState = gameStateHistory.peek();
        updateSliderBitboards();
        hasCachedInCheckValue = true;
        cachedInCheckValue = false;
    }

    // Calculate in check value
    public boolean calculateInCheckState() {
        int kingSquareIdx = kingSquare[moveColourIndex()];
        long blockers = allPiecesBitboard;

        if (enemyOrthogonalSliders != 0) {
            long rookAttacks = Magic.getRookAttacks(kingSquareIdx, blockers);
            if ((rookAttacks & enemyOrthogonalSliders) != 0) {
                return true;
            }
        }
        if (enemyDiagonalSliders != 0) {
            long bishopAttacks = Magic.getBishopAttacks(kingSquareIdx, blockers);
            if ((bishopAttacks & enemyDiagonalSliders) != 0) {
                return true;
            }
        }

        long enemyKnights = pieceBitboards[PieceHelper.makePiece(PieceHelper.Knight, opponentColour())];
        if ((Bits.KnightAttacks[kingSquareIdx] & enemyKnights) != 0) {
            return true;
        }

        long enemyPawns = pieceBitboards[PieceHelper.makePiece(PieceHelper.Pawn, opponentColour())];
        long pawnAttackMask = isWhiteToMove ? Bits.WhitePawnAttacks[kingSquareIdx] : Bits.BlackPawnAttacks[kingSquareIdx];
        if ((pawnAttackMask & enemyPawns) != 0) {
            return true;
        }

        return false;
    }

    // Load the starting position
    public void loadStartPosition() {
        loadPosition(FenUtility.StartPositionFEN);
    }

    // Load custom position from fen string
    public void loadPosition(String fen) {
        loadPosition(FenUtility.positionFromFen(fen));
    }

    public void loadPosition(FenUtility.PositionInfo posInfo) {
        startPositionInfo = posInfo;
        initialize();

        for (int squareIndex = 0; squareIndex < 64; squareIndex++) {
            int piece = posInfo.squares[squareIndex];
            int pieceType = PieceHelper.pieceType(piece);
            int colourIndex = PieceHelper.isWhite(piece) ? WhiteIndex : BlackIndex;
            square[squareIndex] = piece;

            if (piece != PieceHelper.None) {
                pieceBitboards[piece] = BitBoardUtility.setSquare(pieceBitboards[piece], squareIndex);
                colourBitboards[colourIndex] = BitBoardUtility.setSquare(colourBitboards[colourIndex], squareIndex);
                if (pieceType == PieceHelper.King) {
                    kingSquare[colourIndex] = squareIndex;
                }
                pieceLists[piece].addPieceAtSquare(squareIndex);
                totalPieceCountWithoutPawnsAndKings += (pieceType == PieceHelper.Pawn || pieceType == PieceHelper.King) ? 0 : 1;
            }
        }

        isWhiteToMove = posInfo.whiteToMove;
        allPiecesBitboard = colourBitboards[WhiteIndex] | colourBitboards[BlackIndex];
        updateSliderBitboards();

        int whiteCastle = ((posInfo.whiteCastleKingside) ? 1 << 0 : 0) | ((posInfo.whiteCastleQueenside) ? 1 << 1 : 0);
        int blackCastle = ((posInfo.blackCastleKingside) ? 1 << 2 : 0) | ((posInfo.blackCastleQueenside) ? 1 << 3 : 0);
        int castlingRights = whiteCastle | blackCastle;

        plyCount = (posInfo.moveCount - 1) * 2 + (isWhiteToMove ? 0 : 1);

        currentGameState = new GameState(PieceHelper.None, posInfo.epFile, castlingRights, posInfo.fiftyMovePlyCount, 0);
        long zobristKey = Zobrist.calculateZobristKey(this);
        currentGameState = new GameState(PieceHelper.None, posInfo.epFile, castlingRights, posInfo.fiftyMovePlyCount, zobristKey);

        repetitionPositionHistory.push(zobristKey);
        gameStateHistory.push(currentGameState);
        repetitionPositionHistoryFen.push(FenUtility.currentFen(this));
    }

    void updateSliderBitboards() {
        int friendlyRook = PieceHelper.makePiece(PieceHelper.Rook, moveColour());
        int friendlyQueen = PieceHelper.makePiece(PieceHelper.Queen, moveColour());
        int friendlyBishop = PieceHelper.makePiece(PieceHelper.Bishop, moveColour());
        friendlyOrthogonalSliders = pieceBitboards[friendlyRook] | pieceBitboards[friendlyQueen];
        friendlyDiagonalSliders = pieceBitboards[friendlyBishop] | pieceBitboards[friendlyQueen];

        int enemyRook = PieceHelper.makePiece(PieceHelper.Rook, opponentColour());
        int enemyQueen = PieceHelper.makePiece(PieceHelper.Queen, opponentColour());
        int enemyBishop = PieceHelper.makePiece(PieceHelper.Bishop, opponentColour());
        enemyOrthogonalSliders = pieceBitboards[enemyRook] | pieceBitboards[enemyQueen];
        enemyDiagonalSliders = pieceBitboards[enemyBishop] | pieceBitboards[enemyQueen];
    }

    void initialize() {
        allGameMoves = new ArrayList<>();
        square = new int[64];
        kingSquare = new int[2];

        repetitionPositionHistory = new Stack<>();
        repetitionPositionHistoryFen = new Stack<>();
        gameStateHistory = new Stack<>();

        currentGameState = new GameState();
        plyCount = 0;

        knights = new PieceList[] { new PieceList(10), new PieceList(10) };
        pawns = new PieceList[] { new PieceList(8), new PieceList(8) };
        rooks = new PieceList[] { new PieceList(10), new PieceList(10) };
        bishops = new PieceList[] { new PieceList(10), new PieceList(10) };
        queens = new PieceList[] { new PieceList(9), new PieceList(9) };
        kings = new PieceList[] { new PieceList(1), new PieceList(1) };

        pieceLists = new PieceList[PieceHelper.MaxPieceIndex + 1];
        pieceLists[PieceHelper.WhitePawn] = pawns[WhiteIndex];
        pieceLists[PieceHelper.WhiteKnight] = knights[WhiteIndex];
        pieceLists[PieceHelper.WhiteBishop] = bishops[WhiteIndex];
        pieceLists[PieceHelper.WhiteRook] = rooks[WhiteIndex];
        pieceLists[PieceHelper.WhiteQueen] = queens[WhiteIndex];
        pieceLists[PieceHelper.WhiteKing] = kings[WhiteIndex];

        pieceLists[PieceHelper.BlackPawn] = pawns[BlackIndex];
        pieceLists[PieceHelper.BlackKnight] = knights[BlackIndex];
        pieceLists[PieceHelper.BlackBishop] = bishops[BlackIndex];
        pieceLists[PieceHelper.BlackRook] = rooks[BlackIndex];
        pieceLists[PieceHelper.BlackQueen] = queens[BlackIndex];
        pieceLists[PieceHelper.BlackKing] = kings[BlackIndex];

        totalPieceCountWithoutPawnsAndKings = 0;

        pieceBitboards = new long[PieceHelper.MaxPieceIndex + 1];
        colourBitboards = new long[2];
        allPiecesBitboard = 0;
    }
}
