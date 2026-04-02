package MyBot;

import API.*;
import static API.BitboardHelper.*;
import java.util.Arrays;

/**
 * MyBot - Java translation of the C# chess bot.
 * Note: This is a simplified version. The original C# version uses advanced
 * features like tuples and ref returns that need careful translation.
 */
public class MyBot implements IChessBot {
    
    public int maxSearchTime, searchingDepth, lastScore;
    
    Timer timer;
    Board board;
    
    Move searchBestMove, rootBestMove;
    
    // Transposition table - simplified from C# tuple array
    public static class TTEntry {
        public long hash;
        public int moveRaw;
        public int score;
        public int depth;
        public int bound; // BOUND_EXACT=[1, 2147483647), BOUND_LOWER=2147483647, BOUND_UPPER=0
    }
    
    public final TTEntry[] transpositionTable = new TTEntry[0x800000];
    
    // Piece-to history tables, per-color
    public final int[][][] history = new int[2][7][64];
    
    public final long[] packedData;
    
    public MyBot() {
        // Initialize transposition table
        for (int i = 0; i < transpositionTable.length; i++) {
            transpositionTable[i] = new TTEntry();
        }
        
        packedData = new long[] {
            0x0000000000000000L, 0x2328170f2d2a1401L, 0x1f1f221929211507L, 0x18202a1c2d261507L,
            0x252e3022373a230fL, 0x585b47456d65321cL, 0x8d986f66a5a85f50L, 0x0002000300070005L,
            0xfffdfffd00060001L, 0x2b1f011d20162306L, 0x221c0b171f15220dL, 0x1b1b131b271c1507L,
            0x232d212439321f0bL, 0x5b623342826c2812L, 0x8db65b45c8c01014L, 0x0000000000000000L,
            0x615a413e423a382eL, 0x6f684f506059413cL, 0x82776159705a5543L, 0x8b8968657a6a6150L,
            0x948c7479826c6361L, 0x7e81988f73648160L, 0x766f7a7e70585c4eL, 0x6c7956116e100000L,
            0x3a3d2d2840362f31L, 0x3c372a343b3a3838L, 0x403e2e343c433934L, 0x373e3b2e423b2f37L,
            0x383b433c45433634L, 0x353d4b4943494b41L, 0x46432e354640342bL, 0x55560000504f0511L,
            0x878f635c8f915856L, 0x8a8b5959898e5345L, 0x8f9054518f8e514cL, 0x96985a539a974a4cL,
            0x9a9c67659e9d5f59L, 0x989c807a9b9c7a6aL, 0xa09f898ba59c6f73L, 0xa1a18386a09b7e84L,
            0xbcac7774b8c9736aL, 0xbab17b7caebd7976L, 0xc9ce7376cac57878L, 0xe4de6f70dcd87577L,
            0xf4ef7175eedc7582L, 0xf9fa8383dfe3908eL, 0xfffe7a81f4ec707fL, 0xdfe79b94e1ee836cL,
            0x2027252418003d38L, 0x4c42091d31193035L, 0x5e560001422c180aL, 0x6e6200004d320200L,
            0x756c000e5f3c1001L, 0x6f6c333f663e3f1dL, 0x535b55395c293c1bL, 0x2f1e3d5e22005300L,
            0x004c0037004b001fL, 0x00e000ca00be00adL, 0x02e30266018800ebL, 0xffdcffeeffddfff3L,
            0xfff9000700010007L, 0xffe90003ffeefff4L, 0x00000000fff5000dL,
        };
    }
    
    public int evalWeight(int item) {
        return (int)(packedData[item >> 1] >> item * 32);
    }
    
    @Override
    public Move think(Board boardOrig, Timer timerOrig) {
        board = boardOrig;
        timer = timerOrig;
        
        maxSearchTime = timer.millisecondsRemaining() / 4;
        searchingDepth = 1;
        
        do {
            try {
                // Aspiration windows
                int score = negamax(lastScore - 20, lastScore + 20, searchingDepth);
                if (Math.abs(lastScore - score) >= 20) {
                    negamax(-32000, 32000, searchingDepth);
                }
                rootBestMove = searchBestMove;
            } catch (RuntimeException e) {
                // out of time
                break;
            }
        } while (++searchingDepth <= 200 && timer.millisecondsElapsedThisTurn() < maxSearchTime / 10);
        
        return rootBestMove;
    }
    
    public int negamax(int alpha, int beta, int depth) {
        // abort search if out of time, but we must search at least depth 1
        if (timer.millisecondsElapsedThisTurn() >= maxSearchTime && searchingDepth > 1) {
            throw new RuntimeException("Out of time");
        }
        
        int ttIndex = (int)(board.zobristKey() & 0x7FFFFF);
        TTEntry tt = transpositionTable[ttIndex];
        
        // Capture TT entry values at start (like C# tuple deconstruction)
        long ttHash = tt.hash;
        int ttMoveRaw = tt.moveRaw;
        int ttScore = tt.score;
        int ttDepth = tt.depth;
        int ttBound = tt.bound;
        
        boolean ttHit = ttHash == board.zobristKey();
        boolean nonPv = alpha + 1 == beta;
        boolean inQSearch = depth <= 0;
        
        int eval = 0x000b000a; // tempo
        int bestScore = board.plyCount() - 30000;
        int oldAlpha = alpha;
        
        int moveCount = 0;
        int quietsToCheck = (0b010111001010000101000100000000 >> depth * 6) & 0b111111;
        int tmp = 0;
        
        if (ttHit) {
            boolean cutoffCondition = false;
            if (ttBound == 2147483647) { // BOUND_LOWER
                cutoffCondition = ttScore >= beta;
            } else if (ttBound == 0) { // BOUND_UPPER
                // Only use upper bounds for cutoff in non-PV nodes with sufficient depth
                // This avoids stale shallow entries causing incorrect cutoffs
                cutoffCondition = nonPv && ttDepth >= 2 && ttScore <= alpha;
            } else { // BOUND_EXACT
                cutoffCondition = nonPv || inQSearch;
            }
            
            if (ttDepth >= depth && cutoffCondition) {
                return ttScore;
            }
        } else if (depth > 3) {
            // Internal iterative reduction
            depth--;
        }
        
        // Evaluate position - always use fresh evaluation, TT eval can be stale
        eval = evaluate() / 24;
        
        if (inQSearch) {
            // stand pat in quiescence search
            alpha = Math.max(alpha, bestScore = eval);
        } else if (nonPv && eval >= beta && board.trySkipTurn()) {
            // Pruning based on null move observation
            bestScore = depth <= 4
                ? eval - 58 * depth // Reverse Futility Pruning
                : -negamax(-beta, -alpha, (depth * 100 + beta - eval) / 186 - 1); // Adaptive Null Move Pruning
            board.undoSkipTurn();
        }
        
        if (bestScore >= beta) {
            return bestScore;
        }
        
        if (board.isInStalemate()) {
            return 0;
        }
        
        Move[] moves = board.getLegalMoves(inQSearch);
        int[] scores = new int[moves.length];
        
        // Score moves - use captured ttMoveRaw
        for (int i = 0; i < moves.length; i++) {
            Move move = moves[i];
            scores[i] -= ttHit && move.rawValue() == ttMoveRaw ? 1000000
                : Math.max(
                    move.capturePieceType().ordinal() * 32768 - move.movePieceType().ordinal() - 16384,
                    historyValue(move)
                );
        }
        
        // Sort moves by score using insertion sort
        for (int i = 1; i < moves.length; i++) {
            Move keyMove = moves[i];
            int keyScore = scores[i];
            int j = i - 1;
            while (j >= 0 && scores[j] > keyScore) {
                moves[j + 1] = moves[j];
                scores[j + 1] = scores[j];
                j--;
            }
            moves[j + 1] = keyMove;
            scores[j + 1] = keyScore;
        }
        
        Move bestMove = new Move();
        
        for (Move move : moves) {
            // Delta pruning
            if (inQSearch && eval + (0b1_0100110100_1011001110_0110111010_0110000110_0010110100_0000000000L >> move.capturePieceType().ordinal() * 10 & 0b1_11111_11111) <= alpha)
                break;
            
            board.makeMove(move);
            
            int nextDepth = board.isInCheck() ? depth : depth - 1;
            int reduction = (depth - nextDepth) * Math.max(
                // Late move reduction
                (moveCount * 93 + depth * 144) / 1000
                    // History reduction
                    + scores[moveCount] / 172,
                0
            );
            
            int score = 0;
            if (board.isRepeatedPosition()) {
                score = 0;
            } else {
                // Principal Variation Search with LMR
                if (moveCount != 0) {
                    score = -negamax(~alpha, -alpha, nextDepth - reduction);
                    if (score > alpha && reduction != 0)
                        reduction = 0;
                }
                if (moveCount == 0 || score > alpha)
                    score = -negamax(-beta, -alpha, nextDepth);
            }
            
            board.undoMove(move);
            
            if (score > bestScore) {
                alpha = Math.max(alpha, bestScore = score);
                bestMove = move;
            }
            
            if (score >= beta) {
                if (!move.isCapture()) {
                    // Update history with gravity system
                    int change = (eval - alpha >> 31) ^ depth;
                    change *= change;
                    for (int i = 0; i < moveCount; i++) {
                        Move malusMove = moves[i];
                        if (!malusMove.isCapture()) {
                            int idx1 = board.plyCount() & 1;
                            int idx2 = malusMove.movePieceType().ordinal();
                            int idx3 = malusMove.targetSquare().index;
                            history[idx1][idx2][idx3] -= change + change * history[idx1][idx2][idx3] / 512;
                        }
                    }
                    int idx1 = board.plyCount() & 1;
                    int idx2 = move.movePieceType().ordinal();
                    int idx3 = move.targetSquare().index;
                    history[idx1][idx2][idx3] += change - change * history[idx1][idx2][idx3] / 512;
                }
                break;
            }
            
            // Late move pruning and futility pruning
            if (nonPv && depth <= 4 && !move.isCapture() && (
                // Late move pruning
                quietsToCheck-- == 1 ||
                // Futility pruning  
                eval + 127 * depth < alpha
            ))
                break;
            
            moveCount++;
        }
        
        // Store in transposition table
        // Always overwrite if new depth >= old depth, or if entry is from different position
        boolean shouldStore = ttHash != board.zobristKey() || ttDepth <= Math.max(depth, 0);
        
        if (shouldStore) {
            tt.hash = board.zobristKey();
            tt.moveRaw = alpha > oldAlpha ? bestMove.rawValue() : ttMoveRaw;
            tt.score = clamp(bestScore, -20000, 20000);
            tt.depth = Math.max(depth, 0);
            tt.bound = bestScore >= beta ? 2147483647 : (alpha - oldAlpha);
        }
        
        searchBestMove = bestMove;
        
        return lastScore = bestScore;
    }
    
    int evaluate() {
        long pieces = board.allPiecesBitboard();
        int eval = 0;
        int phase = 0;
        boolean isWhite;
        
        while (pieces != 0) {
            BitboardHelper.LSBResult lsb = BitboardHelper.clearAndGetIndexOfLSB(pieces);
            pieces = lsb.bitboard;
            int sqIndex = lsb.index;
            
            Piece piece = board.getPiece(new Square(sqIndex));
            PieceType pieceTypeEnum = piece.pieceType;
            isWhite = piece.isWhite;
            
            int pieceType = pieceTypeEnum.ordinal();
            
            // Virtual pawn type - pawns on opposite half of king are type 0
            Square kingSq = board.getKingSquare(isWhite);
            int kingFile = kingSq.file();
            int sqFile = sqIndex & 0b111;
            pieceType -= (sqFile ^ kingFile) >> 1 >> pieceType;
            
            // Calculate piece square table index
            int rankFlip = isWhite ? 0 : 0b111;
            int pstRank = (sqIndex >> 3) ^ rankFlip;
            int pstFile = sqIndex & 0b111;
            
            int sqScore = 
                // Material
                evalWeight(112 + pieceType)
                // PST - piece square table
                + (int)((packedData[pieceType * 8 + pstRank] >> ((0x01455410 >> pstFile * 4) & 0xF) * 8) & 0xFF00FF)
                // Mobility - use Min(5, pieceType) like C# to cap at queen
            + evalWeight(11 + pieceType) * BitboardHelper.getNumberOfSetBits(
                BitboardHelper.getSliderAttacks(
                    pieceType >= 5 ? PieceType.Queen : pieceTypeEnum, 
                    new Square(sqIndex), 
                    board
                )
            )
                // Own pawn ahead
                + evalWeight(118 + pieceType) * BitboardHelper.getNumberOfSetBits(
                    (isWhite ? 0x0101010101010100L << sqIndex : 0x0080808080808080L >> 63 - sqIndex)
                        & board.getPieceBitboard(PieceType.Pawn, isWhite)
                );
            
            eval += isWhite == board.isWhiteToMove() ? sqScore : -sqScore;
            phase += (0x0421100 >> pieceType * 4) & 0xF;
        }
        
        return (short)eval * phase + eval / 0x10000 * (24 - phase);
    }
    
    // Helper for mobility evaluation
    long getSliderAttacks(PieceType pieceType, Square square, Board board) {
        // Treat king as queen for mobility (king safety)
        PieceType effectiveType = pieceType == PieceType.King ? PieceType.Queen : pieceType;
        return BitboardHelper.getSliderAttacks(effectiveType, square, board);
    }
    
    int historyValue(Move move) {
        return history[board.plyCount() & 1][move.movePieceType().ordinal()][move.targetSquare().index];
    }
    
    void historyValue(Move move, int delta) {
        history[board.plyCount() & 1][move.movePieceType().ordinal()][move.targetSquare().index] += delta;
    }
    
    int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
