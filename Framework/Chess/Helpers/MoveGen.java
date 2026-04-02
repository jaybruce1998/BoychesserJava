package Framework.Chess.Helpers;

import Framework.Chess.*;
import Framework.Chess.Helpers.BoardHelper;

public class MoveGen {

    public static final int MaxMoves = 218;

    boolean isWhiteToMove;
    int friendlyColour;
    int friendlyKingSquare;
    int friendlyIndex;
    int enemyIndex;

    boolean inCheck;
    boolean inDoubleCheck;

    long checkRayBitmask;
    long pinRays;
    long notPinRays;
    long opponentAttackMapNoPawns;
    public long opponentAttackMap;
    public long opponentPawnAttackMap;
    long opponentSlidingAttackMap;

    boolean generateNonCapture;
    Board board;
    int currMoveIndex;

    long enemyPieces;
    long friendlyPieces;
    long allPieces;
    long emptySquares;
    long emptyOrEnemySquares;
    long moveTypeMask;
    boolean hasInitializedCurrentPosition;

    public MoveGen() {
        board = new Board();
    }

    public boolean isInitialized() {
        return hasInitializedCurrentPosition;
    }

    public void notifyPositionChanged() {
        hasInitializedCurrentPosition = false;
    }

    public long getOpponentAttackMap(Board board) {
        init(board);
        return opponentAttackMap;
    }

    public boolean noLegalMovesInPosition(Board board) {
        API.Move[] moves = new API.Move[128];
        generateNonCapture = true;
        init(board);
        currMoveIndex = 0;
        generateKingMoves(moves);
        if (currMoveIndex > 0) return false;
        if (!inDoubleCheck) {
            generateKnightMoves(moves);
            if (currMoveIndex > 0) return false;
            generatePawnMoves(moves);
            if (currMoveIndex > 0) return false;
            generateSlidingMoves(moves, true);
            if (currMoveIndex > 0) return false;
        }
        return true;
    }

    public int generateMoves(API.Move[] moves, Board board, boolean includeQuietMoves) {
        generateNonCapture = includeQuietMoves;
        init(board);
        currMoveIndex = 0;
        generateKingMoves(moves);
        if (!inDoubleCheck) {
            generateSlidingMoves(moves);
            generateKnightMoves(moves);
            generatePawnMoves(moves);
        }
        return currMoveIndex;
    }

    public boolean inCheck() {
        return inCheck;
    }

    public void init(Board board) {
        this.board = board;
        currMoveIndex = 0;

        if (hasInitializedCurrentPosition) {
            moveTypeMask = generateNonCapture ? ~0L : enemyPieces;
            return;
        }

        hasInitializedCurrentPosition = true;
        inCheck = false;
        inDoubleCheck = false;
        checkRayBitmask = 0;
        pinRays = 0;

        isWhiteToMove = board.moveColour() == PieceHelper.White;
        friendlyColour = board.moveColour();
        friendlyKingSquare = board.kingSquare[board.moveColourIndex()];
        friendlyIndex = board.moveColourIndex();
        enemyIndex = 1 - friendlyIndex;

        enemyPieces = board.colourBitboards[enemyIndex];
        friendlyPieces = board.colourBitboards[friendlyIndex];
        allPieces = board.allPiecesBitboard;
        emptySquares = ~allPieces;
        emptyOrEnemySquares = emptySquares | enemyPieces;
        moveTypeMask = generateNonCapture ? ~0L : enemyPieces;

        calculateAttackData();
    }

    API.Move createAPIMove(int startSquare, int targetSquare, int flag) {
        int movePieceType = PieceHelper.pieceType(board.square[startSquare]);
        return createAPIMove(startSquare, targetSquare, flag, movePieceType);
    }

    API.Move createAPIMove(int startSquare, int targetSquare, int flag, int movePieceType) {
        int capturePieceType = PieceHelper.pieceType(board.square[targetSquare]);
        if (flag == Move.EnPassantCaptureFlag) {
            capturePieceType = PieceHelper.Pawn;
        }
        return new API.Move(new Move(startSquare, targetSquare, flag), movePieceType, capturePieceType);
    }

    void generateKingMoves(API.Move[] moves) {
        long legalMask = ~(opponentAttackMap | friendlyPieces);
        long kingMoves = Bits.KingMoves[friendlyKingSquare] & legalMask & moveTypeMask;
        while (kingMoves != 0) {
            BitBoardUtility.PopLSBResult result = BitBoardUtility.popLSB(kingMoves);
            int targetSquare = result.index;
            kingMoves = result.bitboard;
            moves[currMoveIndex++] = createAPIMove(friendlyKingSquare, targetSquare, 0, PieceHelper.King);
        }

        if (!inCheck && generateNonCapture) {
            long castleBlockers = opponentAttackMap | board.allPiecesBitboard;
            if (board.currentGameState.hasKingsideCastleRight(board.isWhiteToMove)) {
                long castleMask = board.isWhiteToMove ? Bits.WhiteKingsideMask : Bits.BlackKingsideMask;
                if ((castleMask & castleBlockers) == 0) {
                    int targetSquare = board.isWhiteToMove ? BoardHelper.g1 : BoardHelper.g8;
                    moves[currMoveIndex++] = createAPIMove(friendlyKingSquare, targetSquare, Move.CastleFlag, PieceHelper.King);
                }
            }
            if (board.currentGameState.hasQueensideCastleRight(board.isWhiteToMove)) {
                long castleMask = board.isWhiteToMove ? Bits.WhiteQueensideMask2 : Bits.BlackQueensideMask2;
                long castleBlockMask = board.isWhiteToMove ? Bits.WhiteQueensideMask : Bits.BlackQueensideMask;
                if ((castleMask & castleBlockers) == 0 && (castleBlockMask & board.allPiecesBitboard) == 0) {
                    int targetSquare = board.isWhiteToMove ? BoardHelper.c1 : BoardHelper.c8;
                    moves[currMoveIndex++] = createAPIMove(friendlyKingSquare, targetSquare, Move.CastleFlag, PieceHelper.King);
                }
            }
        }
    }

    void generateSlidingMoves(API.Move[] moves) {
        generateSlidingMoves(moves, false);
    }

    void generateSlidingMoves(API.Move[] moves, boolean exitEarly) {
        long moveMask = emptyOrEnemySquares & checkRayBitmask & moveTypeMask;
        long orthogonalSliders = board.friendlyOrthogonalSliders;
        long diagonalSliders = board.friendlyDiagonalSliders;

        if (inCheck) {
            orthogonalSliders &= ~pinRays;
            diagonalSliders &= ~pinRays;
        }

        while (orthogonalSliders != 0) {
            BitBoardUtility.PopLSBResult result = BitBoardUtility.popLSB(orthogonalSliders);
            int startSquare = result.index;
            orthogonalSliders = result.bitboard;
            long moveSquares = Magic.getRookAttacks(startSquare, allPieces) & moveMask;
            if (isPinned(startSquare)) {
                moveSquares &= PrecomputedMoveData.alignMask[startSquare][friendlyKingSquare];
            }
            while (moveSquares != 0) {
                BitBoardUtility.PopLSBResult innerResult = BitBoardUtility.popLSB(moveSquares);
                int targetSquare = innerResult.index;
                moveSquares = innerResult.bitboard;
                moves[currMoveIndex++] = createAPIMove(startSquare, targetSquare, 0);
                if (exitEarly) return;
            }
        }

        while (diagonalSliders != 0) {
            BitBoardUtility.PopLSBResult result = BitBoardUtility.popLSB(diagonalSliders);
            int startSquare = result.index;
            diagonalSliders = result.bitboard;
            long moveSquares = Magic.getBishopAttacks(startSquare, allPieces) & moveMask;
            if (isPinned(startSquare)) {
                moveSquares &= PrecomputedMoveData.alignMask[startSquare][friendlyKingSquare];
            }
            while (moveSquares != 0) {
                BitBoardUtility.PopLSBResult innerResult = BitBoardUtility.popLSB(moveSquares);
                int targetSquare = innerResult.index;
                moveSquares = innerResult.bitboard;
                moves[currMoveIndex++] = createAPIMove(startSquare, targetSquare, 0);
                if (exitEarly) return;
            }
        }
    }

    void generateKnightMoves(API.Move[] moves) {
        int friendlyKnightPiece = PieceHelper.makePiece(PieceHelper.Knight, board.moveColour());
        long knights = board.pieceBitboards[friendlyKnightPiece] & notPinRays;
        long moveMask = emptyOrEnemySquares & checkRayBitmask & moveTypeMask;

        while (knights != 0) {
            BitBoardUtility.PopLSBResult result = BitBoardUtility.popLSB(knights);
            int knightSquare = result.index;
            knights = result.bitboard;
            long moveSquares = Bits.KnightAttacks[knightSquare] & moveMask;
            while (moveSquares != 0) {
                BitBoardUtility.PopLSBResult innerResult = BitBoardUtility.popLSB(moveSquares);
                int targetSquare = innerResult.index;
                moveSquares = innerResult.bitboard;
                moves[currMoveIndex++] = createAPIMove(knightSquare, targetSquare, 0, PieceHelper.Knight);
            }
        }
    }

    void generatePawnMoves(API.Move[] moves) {
        int pushDir = board.isWhiteToMove ? 1 : -1;
        int pushOffset = pushDir * 8;

        int friendlyPawnPiece = PieceHelper.makePiece(PieceHelper.Pawn, board.moveColour());
        long pawns = board.pieceBitboards[friendlyPawnPiece];

        long promotionRankMask = board.isWhiteToMove ? Bits.Rank8 : Bits.Rank1;
        long singlePush = BitBoardUtility.shift(pawns, pushOffset) & emptySquares;
        long pushPromotions = singlePush & promotionRankMask & checkRayBitmask;

        long captureEdgeFileMask = board.isWhiteToMove ? Bits.NotAFile : Bits.NotHFile;
        long captureEdgeFileMask2 = board.isWhiteToMove ? Bits.NotHFile : Bits.NotAFile;
        long captureA = BitBoardUtility.shift(pawns & captureEdgeFileMask, pushDir * 7) & enemyPieces;
        long captureB = BitBoardUtility.shift(pawns & captureEdgeFileMask2, pushDir * 9) & enemyPieces;

        long singlePushNoPromotions = singlePush & ~promotionRankMask & checkRayBitmask;
        long capturePromotionsA = captureA & promotionRankMask & checkRayBitmask;
        long capturePromotionsB = captureB & promotionRankMask & checkRayBitmask;

        captureA &= checkRayBitmask & ~promotionRankMask;
        captureB &= checkRayBitmask & ~promotionRankMask;

        if (generateNonCapture) {
            while (singlePushNoPromotions != 0) {
                BitBoardUtility.PopLSBResult result = BitBoardUtility.popLSB(singlePushNoPromotions);
                int targetSquare = result.index;
                singlePushNoPromotions = result.bitboard;
                int startSquare = targetSquare - pushOffset;
                if (!isPinned(startSquare) || PrecomputedMoveData.alignMask[startSquare][friendlyKingSquare] == PrecomputedMoveData.alignMask[targetSquare][friendlyKingSquare]) {
                    moves[currMoveIndex++] = createAPIMove(startSquare, targetSquare, 0, PieceHelper.Pawn);
                }
            }

            long doublePushTargetRankMask = board.isWhiteToMove ? Bits.Rank4 : Bits.Rank5;
            long doublePush = BitBoardUtility.shift(singlePush, pushOffset) & emptySquares & doublePushTargetRankMask & checkRayBitmask;

            while (doublePush != 0) {
                BitBoardUtility.PopLSBResult result = BitBoardUtility.popLSB(doublePush);
                int targetSquare = result.index;
                doublePush = result.bitboard;
                int startSquare = targetSquare - pushOffset * 2;
                if (!isPinned(startSquare) || PrecomputedMoveData.alignMask[startSquare][friendlyKingSquare] == PrecomputedMoveData.alignMask[targetSquare][friendlyKingSquare]) {
                    moves[currMoveIndex++] = createAPIMove(startSquare, targetSquare, Move.PawnTwoUpFlag, PieceHelper.Pawn);
                }
            }
        }

        while (captureA != 0) {
            BitBoardUtility.PopLSBResult result = BitBoardUtility.popLSB(captureA);
            int targetSquare = result.index;
            captureA = result.bitboard;
            int startSquare = targetSquare - pushDir * 7;
            if (!isPinned(startSquare) || PrecomputedMoveData.alignMask[startSquare][friendlyKingSquare] == PrecomputedMoveData.alignMask[targetSquare][friendlyKingSquare]) {
                moves[currMoveIndex++] = createAPIMove(startSquare, targetSquare, 0, PieceHelper.Pawn);
            }
        }

        while (captureB != 0) {
            BitBoardUtility.PopLSBResult result = BitBoardUtility.popLSB(captureB);
            int targetSquare = result.index;
            captureB = result.bitboard;
            int startSquare = targetSquare - pushDir * 9;
            if (!isPinned(startSquare) || PrecomputedMoveData.alignMask[startSquare][friendlyKingSquare] == PrecomputedMoveData.alignMask[targetSquare][friendlyKingSquare]) {
                moves[currMoveIndex++] = createAPIMove(startSquare, targetSquare, 0, PieceHelper.Pawn);
            }
        }

        if (generateNonCapture) {
            while (pushPromotions != 0) {
                BitBoardUtility.PopLSBResult result = BitBoardUtility.popLSB(pushPromotions);
                int targetSquare = result.index;
                pushPromotions = result.bitboard;
                int startSquare = targetSquare - pushOffset;
                if (!isPinned(startSquare)) {
                    generatePromotions(moves, startSquare, targetSquare);
                }
            }
        }

        while (capturePromotionsA != 0) {
            BitBoardUtility.PopLSBResult result = BitBoardUtility.popLSB(capturePromotionsA);
            int targetSquare = result.index;
            capturePromotionsA = result.bitboard;
            int startSquare = targetSquare - pushDir * 7;
            if (!isPinned(startSquare) || PrecomputedMoveData.alignMask[startSquare][friendlyKingSquare] == PrecomputedMoveData.alignMask[targetSquare][friendlyKingSquare]) {
                generatePromotions(moves, startSquare, targetSquare);
            }
        }

        while (capturePromotionsB != 0) {
            BitBoardUtility.PopLSBResult result = BitBoardUtility.popLSB(capturePromotionsB);
            int targetSquare = result.index;
            capturePromotionsB = result.bitboard;
            int startSquare = targetSquare - pushDir * 9;
            if (!isPinned(startSquare) || PrecomputedMoveData.alignMask[startSquare][friendlyKingSquare] == PrecomputedMoveData.alignMask[targetSquare][friendlyKingSquare]) {
                generatePromotions(moves, startSquare, targetSquare);
            }
        }

        if (board.currentGameState.enPassantFile > 0) {
            int epFileIndex = board.currentGameState.enPassantFile - 1;
            int epRankIndex = board.isWhiteToMove ? 5 : 2;
            int targetSquare = epRankIndex * 8 + epFileIndex;
            int capturedPawnSquare = targetSquare - pushOffset;

            if (BitBoardUtility.containsSquare(checkRayBitmask, capturedPawnSquare)) {
                long pawnsThatCanCaptureEp = pawns & BitBoardUtility.pawnAttacks(1L << targetSquare, !board.isWhiteToMove);
                while (pawnsThatCanCaptureEp != 0) {
                    BitBoardUtility.PopLSBResult result = BitBoardUtility.popLSB(pawnsThatCanCaptureEp);
                    int startSquare = result.index;
                    pawnsThatCanCaptureEp = result.bitboard;
                    if (!isPinned(startSquare) || PrecomputedMoveData.alignMask[startSquare][friendlyKingSquare] == PrecomputedMoveData.alignMask[targetSquare][friendlyKingSquare]) {
                        if (!inCheckAfterEnPassant(startSquare, targetSquare, capturedPawnSquare)) {
                            moves[currMoveIndex++] = createAPIMove(startSquare, targetSquare, Move.EnPassantCaptureFlag, PieceHelper.Pawn);
                        }
                    }
                }
            }
        }
    }

    void generatePromotions(API.Move[] moves, int startSquare, int targetSquare) {
        moves[currMoveIndex++] = createAPIMove(startSquare, targetSquare, Move.PromoteToQueenFlag, PieceHelper.Pawn);
        if (generateNonCapture) {
            moves[currMoveIndex++] = createAPIMove(startSquare, targetSquare, Move.PromoteToKnightFlag, PieceHelper.Pawn);
            moves[currMoveIndex++] = createAPIMove(startSquare, targetSquare, Move.PromoteToRookFlag, PieceHelper.Pawn);
            moves[currMoveIndex++] = createAPIMove(startSquare, targetSquare, Move.PromoteToBishopFlag, PieceHelper.Pawn);
        }
    }

    boolean isPinned(int square) {
        return ((pinRays >> square) & 1) != 0;
    }

    void genSlidingAttackMap() {
        opponentSlidingAttackMap = 0;
        updateSlideAttack(board.enemyOrthogonalSliders, true);
        updateSlideAttack(board.enemyDiagonalSliders, false);
    }

    void updateSlideAttack(long pieceBoard, boolean ortho) {
        long blockers = board.allPiecesBitboard & ~(1L << friendlyKingSquare);
        while (pieceBoard != 0) {
            BitBoardUtility.PopLSBResult result = BitBoardUtility.popLSB(pieceBoard);
            int startSquare = result.index;
            pieceBoard = result.bitboard;
            long moveBoard = ortho ? Magic.getRookAttacks(startSquare, blockers) : Magic.getBishopAttacks(startSquare, blockers);
            opponentSlidingAttackMap |= moveBoard;
        }
    }

    void calculateAttackData() {
        genSlidingAttackMap();
        int startDirIndex = 0;
        int endDirIndex = 8;

        if (board.queens[enemyIndex].getCount() == 0) {
            startDirIndex = (board.rooks[enemyIndex].getCount() > 0) ? 0 : 4;
            endDirIndex = (board.bishops[enemyIndex].getCount() > 0) ? 8 : 4;
        }

        for (int dir = startDirIndex; dir < endDirIndex; dir++) {
            boolean isDiagonal = dir > 3;
            long slider = isDiagonal ? board.enemyDiagonalSliders : board.enemyOrthogonalSliders;
            if ((PrecomputedMoveData.dirRayMask[dir][friendlyKingSquare] & slider) == 0) {
                continue;
            }

            int n = PrecomputedMoveData.numSquaresToEdge[friendlyKingSquare][dir];
            int directionOffset = PrecomputedMoveData.directionOffsets[dir];
            boolean isFriendlyPieceAlongRay = false;
            long rayMask = 0;

            for (int i = 0; i < n; i++) {
                int squareIndex = friendlyKingSquare + directionOffset * (i + 1);
                rayMask |= 1L << squareIndex;
                int piece = board.square[squareIndex];

                if (piece != PieceHelper.None) {
                    if (PieceHelper.isColour(piece, friendlyColour)) {
                        if (!isFriendlyPieceAlongRay) {
                            isFriendlyPieceAlongRay = true;
                        } else {
                            break;
                        }
                    } else {
                        int pieceType = PieceHelper.pieceType(piece);
                        if ((isDiagonal && PieceHelper.isDiagonalSlider(pieceType)) || (!isDiagonal && PieceHelper.isOrthogonalSlider(pieceType))) {
                            if (isFriendlyPieceAlongRay) {
                                pinRays |= rayMask;
                            } else {
                                checkRayBitmask |= rayMask;
                                inDoubleCheck = inCheck;
                                inCheck = true;
                            }
                            break;
                        } else {
                            break;
                        }
                    }
                }
            }
            if (inDoubleCheck) break;
        }

        notPinRays = ~pinRays;

        long opponentKnightAttacks = 0;
        long knights = board.pieceBitboards[PieceHelper.makePiece(PieceHelper.Knight, board.opponentColour())];
        long friendlyKingBoard = board.pieceBitboards[PieceHelper.makePiece(PieceHelper.King, board.moveColour())];

        while (knights != 0) {
            BitBoardUtility.PopLSBResult result = BitBoardUtility.popLSB(knights);
            int knightSquare = result.index;
            knights = result.bitboard;
            long knightAttacks = Bits.KnightAttacks[knightSquare];
            opponentKnightAttacks |= knightAttacks;
            if ((knightAttacks & friendlyKingBoard) != 0) {
                inDoubleCheck = inCheck;
                inCheck = true;
                checkRayBitmask |= 1L << knightSquare;
            }
        }

        opponentPawnAttackMap = 0;
        long opponentPawnsBoard = board.pieceBitboards[PieceHelper.makePiece(PieceHelper.Pawn, board.opponentColour())];
        opponentPawnAttackMap = BitBoardUtility.pawnAttacks(opponentPawnsBoard, !isWhiteToMove);
        if (BitBoardUtility.containsSquare(opponentPawnAttackMap, friendlyKingSquare)) {
            inDoubleCheck = inCheck;
            inCheck = true;
            long possiblePawnAttackOrigins = board.isWhiteToMove ? Bits.WhitePawnAttacks[friendlyKingSquare] : Bits.BlackPawnAttacks[friendlyKingSquare];
            long pawnCheckMap = opponentPawnsBoard & possiblePawnAttackOrigins;
            checkRayBitmask |= pawnCheckMap;
        }

        int enemyKingSquare = board.kingSquare[enemyIndex];
        opponentAttackMapNoPawns = opponentSlidingAttackMap | opponentKnightAttacks | Bits.KingMoves[enemyKingSquare];
        opponentAttackMap = opponentAttackMapNoPawns | opponentPawnAttackMap;

        if (!inCheck) {
            checkRayBitmask = ~0L;
        }
    }

    boolean inCheckAfterEnPassant(int startSquare, int targetSquare, int epCaptureSquare) {
        long enemyOrtho = board.enemyOrthogonalSliders;
        if (enemyOrtho != 0) {
            long maskedBlockers = (allPieces ^ (1L << epCaptureSquare | 1L << startSquare | 1L << targetSquare));
            long rookAttacks = Magic.getRookAttacks(friendlyKingSquare, maskedBlockers);
            return (rookAttacks & enemyOrtho) != 0;
        }
        return false;
    }
}
