package Framework.Chess;

import static Framework.Chess.PrecomputedMoveData.*;
import Framework.Chess.Helpers.BoardHelper;

public class MoveGenerator {
    
    public static final int MaxMoves = 218;

    boolean isWhiteToMove;
    int friendlyColour;
    int opponentColour;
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

    boolean generateQuietMoves;
    Board board;
    int currMoveIndex;

    long enemyPieces;
    long friendlyPieces;
    long allPieces;
    long emptySquares;
    long emptyOrEnemySquares;
    long moveTypeMask;

    public Move[] generateMoves(Board board) {
        return generateMoves(board, true);
    }

    public Move[] generateMoves(Board board, boolean includeQuietMoves) {
        Move[] moves = new Move[MaxMoves];
        int count = generateMoves(moves, board, includeQuietMoves);
        Move[] result = new Move[count];
        System.arraycopy(moves, 0, result, 0, count);
        return result;
    }

    public int generateMoves(Move[] moves, Board board, boolean includeQuietMoves) {
        this.board = board;
        generateQuietMoves = includeQuietMoves;
        init();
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

    void init() {
        currMoveIndex = 0;
        inCheck = false;
        inDoubleCheck = false;
        checkRayBitmask = 0;
        pinRays = 0;

        isWhiteToMove = board.moveColour() == PieceHelper.White;
        friendlyColour = board.moveColour();
        opponentColour = board.opponentColour();
        friendlyKingSquare = board.kingSquare[board.moveColourIndex()];
        friendlyIndex = board.moveColourIndex();
        enemyIndex = 1 - friendlyIndex;

        enemyPieces = board.colourBitboards[enemyIndex];
        friendlyPieces = board.colourBitboards[friendlyIndex];
        allPieces = board.allPiecesBitboard;
        emptySquares = ~allPieces;
        emptyOrEnemySquares = emptySquares | enemyPieces;
        moveTypeMask = generateQuietMoves ? ~0L : enemyPieces;

        calculateAttackData();
    }

    void generateKingMoves(Move[] moves) {
        long legalMask = ~(opponentAttackMap | friendlyPieces);
        long kingMoves = Bits.KingMoves[friendlyKingSquare] & legalMask & moveTypeMask;
        while (kingMoves != 0) {
            BitBoardUtility.PopLSBResult result = BitBoardUtility.popLSB(kingMoves);
            int targetSquare = result.index;
            kingMoves = result.bitboard;
            moves[currMoveIndex++] = new Move(friendlyKingSquare, targetSquare, 0);
        }

        if (!inCheck && generateQuietMoves) {
            long castleBlockers = opponentAttackMap | board.allPiecesBitboard;
            if (board.currentGameState.hasKingsideCastleRight(board.isWhiteToMove)) {
                long castleMask = board.isWhiteToMove ? Bits.WhiteKingsideMask : Bits.BlackKingsideMask;
                if ((castleMask & castleBlockers) == 0) {
                    int targetSquare = board.isWhiteToMove ? BoardHelper.g1 : BoardHelper.g8;
                    moves[currMoveIndex++] = new Move(friendlyKingSquare, targetSquare, Move.CastleFlag);
                }
            }
            if (board.currentGameState.hasQueensideCastleRight(board.isWhiteToMove)) {
                long castleMask = board.isWhiteToMove ? Bits.WhiteQueensideMask2 : Bits.BlackQueensideMask2;
                long castleBlockMask = board.isWhiteToMove ? Bits.WhiteQueensideMask : Bits.BlackQueensideMask;
                if ((castleMask & castleBlockers) == 0 && (castleBlockMask & board.allPiecesBitboard) == 0) {
                    int targetSquare = board.isWhiteToMove ? BoardHelper.c1 : BoardHelper.c8;
                    moves[currMoveIndex++] = new Move(friendlyKingSquare, targetSquare, Move.CastleFlag);
                }
            }
        }
    }

    void generateSlidingMoves(Move[] moves) {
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
                moveSquares &= alignMask[startSquare][friendlyKingSquare];
            }
            while (moveSquares != 0) {
                BitBoardUtility.PopLSBResult innerResult = BitBoardUtility.popLSB(moveSquares);
                int targetSquare = innerResult.index;
                moveSquares = innerResult.bitboard;
                moves[currMoveIndex++] = new Move(startSquare, targetSquare, 0);
            }
        }

        while (diagonalSliders != 0) {
            BitBoardUtility.PopLSBResult result = BitBoardUtility.popLSB(diagonalSliders);
            int startSquare = result.index;
            diagonalSliders = result.bitboard;
            long moveSquares = Magic.getBishopAttacks(startSquare, allPieces) & moveMask;
            if (isPinned(startSquare)) {
                moveSquares &= alignMask[startSquare][friendlyKingSquare];
            }
            while (moveSquares != 0) {
                BitBoardUtility.PopLSBResult innerResult = BitBoardUtility.popLSB(moveSquares);
                int targetSquare = innerResult.index;
                moveSquares = innerResult.bitboard;
                moves[currMoveIndex++] = new Move(startSquare, targetSquare, 0);
            }
        }
    }

    void generateKnightMoves(Move[] moves) {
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
                moves[currMoveIndex++] = new Move(knightSquare, targetSquare, 0);
            }
        }
    }

    void generatePawnMoves(Move[] moves) {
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

        if (generateQuietMoves) {
            while (singlePushNoPromotions != 0) {
                BitBoardUtility.PopLSBResult result = BitBoardUtility.popLSB(singlePushNoPromotions);
                int targetSquare = result.index;
                singlePushNoPromotions = result.bitboard;
                int startSquare = targetSquare - pushOffset;
                if (!isPinned(startSquare) || alignMask[startSquare][friendlyKingSquare] == alignMask[targetSquare][friendlyKingSquare]) {
                    moves[currMoveIndex++] = new Move(startSquare, targetSquare, 0);
                }
            }

            long doublePushTargetRankMask = board.isWhiteToMove ? Bits.Rank4 : Bits.Rank5;
            long doublePush = BitBoardUtility.shift(singlePush, pushOffset) & emptySquares & doublePushTargetRankMask & checkRayBitmask;
            while (doublePush != 0) {
                BitBoardUtility.PopLSBResult result = BitBoardUtility.popLSB(doublePush);
                int targetSquare = result.index;
                doublePush = result.bitboard;
                int startSquare = targetSquare - pushOffset * 2;
                if (!isPinned(startSquare) || alignMask[startSquare][friendlyKingSquare] == alignMask[targetSquare][friendlyKingSquare]) {
                    moves[currMoveIndex++] = new Move(startSquare, targetSquare, Move.PawnTwoUpFlag);
                }
            }
        }

        while (captureA != 0) {
            BitBoardUtility.PopLSBResult result = BitBoardUtility.popLSB(captureA);
            int targetSquare = result.index;
            captureA = result.bitboard;
            int startSquare = targetSquare - pushDir * 7;
            if (!isPinned(startSquare) || alignMask[startSquare][friendlyKingSquare] == alignMask[targetSquare][friendlyKingSquare]) {
                moves[currMoveIndex++] = new Move(startSquare, targetSquare, 0);
            }
        }

        while (captureB != 0) {
            BitBoardUtility.PopLSBResult result = BitBoardUtility.popLSB(captureB);
            int targetSquare = result.index;
            captureB = result.bitboard;
            int startSquare = targetSquare - pushDir * 9;
            if (!isPinned(startSquare) || alignMask[startSquare][friendlyKingSquare] == alignMask[targetSquare][friendlyKingSquare]) {
                moves[currMoveIndex++] = new Move(startSquare, targetSquare, 0);
            }
        }

        if (generateQuietMoves) {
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
            if (!isPinned(startSquare) || alignMask[startSquare][friendlyKingSquare] == alignMask[targetSquare][friendlyKingSquare]) {
                generatePromotions(moves, startSquare, targetSquare);
            }
        }

        while (capturePromotionsB != 0) {
            BitBoardUtility.PopLSBResult result = BitBoardUtility.popLSB(capturePromotionsB);
            int targetSquare = result.index;
            capturePromotionsB = result.bitboard;
            int startSquare = targetSquare - pushDir * 9;
            if (!isPinned(startSquare) || alignMask[startSquare][friendlyKingSquare] == alignMask[targetSquare][friendlyKingSquare]) {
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
                    if (!isPinned(startSquare) || alignMask[startSquare][friendlyKingSquare] == alignMask[targetSquare][friendlyKingSquare]) {
                        if (!inCheckAfterEnPassant(startSquare, targetSquare, capturedPawnSquare)) {
                            moves[currMoveIndex++] = new Move(startSquare, targetSquare, Move.EnPassantCaptureFlag);
                        }
                    }
                }
            }
        }
    }

    void generatePromotions(Move[] moves, int startSquare, int targetSquare) {
        moves[currMoveIndex++] = new Move(startSquare, targetSquare, Move.PromoteToQueenFlag);
        if (generateQuietMoves) {
            moves[currMoveIndex++] = new Move(startSquare, targetSquare, Move.PromoteToKnightFlag);
            moves[currMoveIndex++] = new Move(startSquare, targetSquare, Move.PromoteToRookFlag);
            moves[currMoveIndex++] = new Move(startSquare, targetSquare, Move.PromoteToBishopFlag);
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
            if ((dirRayMask[dir][friendlyKingSquare] & slider) == 0) continue;
            int n = numSquaresToEdge[friendlyKingSquare][dir];
            int directionOffset = directionOffsets[dir];
            boolean isFriendlyPieceAlongRay = false;
            long rayMask = 0;
            for (int i = 0; i < n; i++) {
                int squareIndex = friendlyKingSquare + directionOffset * (i + 1);
                rayMask |= 1L << squareIndex;
                int piece = board.square[squareIndex];
                if (piece != PieceHelper.None) {
                    if (PieceHelper.isColour(piece, friendlyColour)) {
                        if (!isFriendlyPieceAlongRay) isFriendlyPieceAlongRay = true;
                        else break;
                    } else {
                        int pieceType = PieceHelper.pieceType(piece);
                        if ((isDiagonal && PieceHelper.isDiagonalSlider(pieceType)) || (!isDiagonal && PieceHelper.isOrthogonalSlider(pieceType))) {
                            if (isFriendlyPieceAlongRay) pinRays |= rayMask;
                            else {
                                checkRayBitmask |= rayMask;
                                inDoubleCheck = inCheck;
                                inCheck = true;
                            }
                            break;
                        } else break;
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
        if (!inCheck) checkRayBitmask = ~0L;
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
