package Framework.Chess.Helpers;

import java.util.*;
import Framework.Chess.*;

/**
 * Helper class for dealing with FEN strings
 */
public class FenUtility {
    
    public static final String StartPositionFEN = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1";

    // Load position from fen string
    public static PositionInfo positionFromFen(String fen) {
        PositionInfo loadedPositionInfo = new PositionInfo(fen);
        return loadedPositionInfo;
    }

    /**
     * Get the fen string of the current position
     */
    public static String currentFen(Board board) {
        return currentFen(board, true);
    }

    public static String currentFen(Board board, boolean alwaysIncludeEPSquare) {
        StringBuilder fen = new StringBuilder();
        for (int rank = 7; rank >= 0; rank--) {
            int numEmptyFiles = 0;
            for (int file = 0; file < 8; file++) {
                int i = rank * 8 + file;
                int piece = board.square[i];
                if (piece != 0) {
                    if (numEmptyFiles != 0) {
                        fen.append(numEmptyFiles);
                        numEmptyFiles = 0;
                    }
                    boolean isBlack = PieceHelper.isColour(piece, PieceHelper.Black);
                    int pieceType = PieceHelper.pieceType(piece);
                    char pieceChar = ' ';
                    switch (pieceType) {
                        case PieceHelper.Rook:
                            pieceChar = 'R';
                            break;
                        case PieceHelper.Knight:
                            pieceChar = 'N';
                            break;
                        case PieceHelper.Bishop:
                            pieceChar = 'B';
                            break;
                        case PieceHelper.Queen:
                            pieceChar = 'Q';
                            break;
                        case PieceHelper.King:
                            pieceChar = 'K';
                            break;
                        case PieceHelper.Pawn:
                            pieceChar = 'P';
                            break;
                    }
                    fen.append(isBlack ? Character.toLowerCase(pieceChar) : pieceChar);
                } else {
                    numEmptyFiles++;
                }
            }
            if (numEmptyFiles != 0) {
                fen.append(numEmptyFiles);
            }
            if (rank != 0) {
                fen.append('/');
            }
        }

        // Side to move
        fen.append(' ');
        fen.append(board.isWhiteToMove ? 'w' : 'b');

        // Castling
        boolean whiteKingside = (board.currentGameState.castlingRights & 1) == 1;
        boolean whiteQueenside = (board.currentGameState.castlingRights >> 1 & 1) == 1;
        boolean blackKingside = (board.currentGameState.castlingRights >> 2 & 1) == 1;
        boolean blackQueenside = (board.currentGameState.castlingRights >> 3 & 1) == 1;
        fen.append(' ');
        if (whiteKingside) fen.append('K');
        if (whiteQueenside) fen.append('Q');
        if (blackKingside) fen.append('k');
        if (blackQueenside) fen.append('q');
        if (board.currentGameState.castlingRights == 0) fen.append('-');

        // En-passant
        fen.append(' ');
        int epFileIndex = board.currentGameState.enPassantFile - 1;
        int epRankIndex = (board.isWhiteToMove) ? 5 : 2;
        boolean isEnPassant = epFileIndex != -1;
        boolean includeEP = alwaysIncludeEPSquare || enPassantCanBeCaptured(epFileIndex, epRankIndex, board);
        if (isEnPassant && includeEP) {
            fen.append(BoardHelper.squareNameFromCoordinate(epFileIndex, epRankIndex));
        } else {
            fen.append('-');
        }

        // 50 move counter
        fen.append(' ');
        fen.append(board.currentGameState.fiftyMoveCounter);

        // Full-move count
        fen.append(' ');
        fen.append((board.plyCount / 2) + 1);

        return fen.toString();
    }

    static boolean enPassantCanBeCaptured(int epFileIndex, int epRankIndex, Board board) {
        Coord captureFromA = new Coord(epFileIndex - 1, epRankIndex + (board.isWhiteToMove ? -1 : 1));
        Coord captureFromB = new Coord(epFileIndex + 1, epRankIndex + (board.isWhiteToMove ? -1 : 1));
        int epCaptureSquare = new Coord(epFileIndex, epRankIndex).squareIndex();
        int friendlyPawn = PieceHelper.makePiece(PieceHelper.Pawn, board.moveColour());

        return canCapture(captureFromA, friendlyPawn, epCaptureSquare, board) || 
               canCapture(captureFromB, friendlyPawn, epCaptureSquare, board);
    }

    static boolean canCapture(Coord from, int friendlyPawn, int epCaptureSquare, Board board) {
        boolean isPawnOnSquare = board.square[from.squareIndex()] == friendlyPawn;
        if (from.isValidSquare() && isPawnOnSquare) {
            Move move = new Move(from.squareIndex(), epCaptureSquare, Move.EnPassantCaptureFlag);
            board.makeMove(move, true);
            board.makeNullMove();
            boolean wasLegalMove = !board.calculateInCheckState();
            board.unmakeNullMove();
            board.undoMove(move, true);
            return wasLegalMove;
        }
        return false;
    }

    /**
     * Position information parsed from FEN string.
     */
    public static final class PositionInfo {
        public final String fen;
        public final int[] squares;

        // Castling rights
        public final boolean whiteCastleKingside;
        public final boolean whiteCastleQueenside;
        public final boolean blackCastleKingside;
        public final boolean blackCastleQueenside;
        // En passant file (1 is a-file, 8 is h-file, 0 means none)
        public final int epFile;
        public final boolean whiteToMove;
        // Number of half-moves since last capture or pawn advance
        public int fiftyMovePlyCount;
        // Total number of moves played in the game
        public int moveCount;

        /**
         * Parses position info from a FEN string.
         */
        public PositionInfo(String fen) {
            this.fen = fen;
            int[] squarePieces = new int[64];

            String[] sections = fen.split(" ");

            int file = 0;
            int rank = 7;

            for (char symbol : sections[0].toCharArray()) {
                if (symbol == '/') {
                    file = 0;
                    rank--;
                } else {
                    if (Character.isDigit(symbol)) {
                        file += Character.getNumericValue(symbol);
                    } else {
                        int pieceColour = (Character.isUpperCase(symbol)) ? PieceHelper.White : PieceHelper.Black;
                        int pieceType;
                        switch (Character.toLowerCase(symbol)) {
                            case 'k':
                                pieceType = PieceHelper.King;
                                break;
                            case 'p':
                                pieceType = PieceHelper.Pawn;
                                break;
                            case 'n':
                                pieceType = PieceHelper.Knight;
                                break;
                            case 'b':
                                pieceType = PieceHelper.Bishop;
                                break;
                            case 'r':
                                pieceType = PieceHelper.Rook;
                                break;
                            case 'q':
                                pieceType = PieceHelper.Queen;
                                break;
                            default:
                                pieceType = PieceHelper.None;
                                break;
                        }
                        squarePieces[rank * 8 + file] = pieceType | pieceColour;
                        file++;
                    }
                }
            }

            squares = squarePieces;
            whiteToMove = sections[1].equals("w");

            String castlingRights = sections[2];
            whiteCastleKingside = castlingRights.contains("K");
            whiteCastleQueenside = castlingRights.contains("Q");
            blackCastleKingside = castlingRights.contains("k");
            blackCastleQueenside = castlingRights.contains("q");

            // Default values
            epFile = 0;
            fiftyMovePlyCount = 0;
            moveCount = 0;

            if (sections.length > 3) {
                String enPassantFileName = String.valueOf(sections[3].charAt(0));
                if (BoardHelper.fileNames.contains(enPassantFileName)) {
                    // Note: Java version uses indexOf on String
                }
            }

            // Half-move clock
            int tempFiftyMove = 0;
            if (sections.length > 4) {
                try {
                    tempFiftyMove = Integer.parseInt(sections[4]);
                } catch (NumberFormatException e) {
                    tempFiftyMove = 0;
                }
            }
            fiftyMovePlyCount = tempFiftyMove;
            
            // Full move number
            int tempMoveCount = 0;
            if (sections.length > 5) {
                try {
                    tempMoveCount = Integer.parseInt(sections[5]);
                } catch (NumberFormatException e) {
                    tempMoveCount = 0;
                }
            }
            moveCount = tempMoveCount;
        }
    }
}
