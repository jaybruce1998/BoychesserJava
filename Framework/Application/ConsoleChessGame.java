package Framework.Application;

import API.*;
import Framework.*;
import Framework.Chess.*;
import Framework.Chess.Helpers.*;
import Framework.Arbiter;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

public class ConsoleChessGame {
    
    Framework.Chess.Board board;
    IChessBot bot;
    MoveGenerator moveGenerator;
    boolean playerIsWhite;
    int botTimeMs;
    int incrementMs;
    boolean gameInProgress;
    Scanner scanner;

    public ConsoleChessGame() {
        moveGenerator = new MoveGenerator();
        board = new Framework.Chess.Board();
        board.loadStartPosition();
        bot = new MyBot.MyBot();
        incrementMs = Settings.IncrementMilliseconds;
        botTimeMs = Settings.GameDurationMilliseconds;
        gameInProgress = true;
        scanner = new Scanner(System.in);
    }

    public void start() {
        System.out.println("Welcome to Chess Challenge - Console Mode");
        System.out.println("=========================================");
        System.out.println();
        System.out.println("Play as (w)hite or (b)lack? ");

        while (true) {
            String input = scanner.nextLine().trim().toLowerCase();
            if (input.equals("w") || input.equals("white")) {
                playerIsWhite = true;
                break;
            } else if (input.equals("b") || input.equals("black")) {
                playerIsWhite = false;
                break;
            }
            System.out.println("Invalid input. Please type 'w' for white or 'b' for black:");
        }

        System.out.println("\nYou are playing as " + (playerIsWhite ? "White" : "Black"));
        System.out.println("Game starting...\n");
        printBoard();

        while (gameInProgress) {
            if (board.isWhiteToMove == playerIsWhite) {
                playerTurn();
            } else {
                botTurn();
            }

            GameResult result = Arbiter.getGameState(board);
            if (result != GameResult.InProgress) {
                gameInProgress = false;
                printBoard();
                System.out.println("\nGame Over: " + result);
            }
        }

        System.out.println("\nPress any key to exit...");
        scanner.nextLine();
    }

    void playerTurn() {
        printBoard();
        System.out.println("\nYour turn (" + (board.isWhiteToMove ? "White" : "Black") + ")");
        System.out.println("Bot time: " + formatTime(botTimeMs) + " | Your time: Unlimited");
        System.out.println("Enter your move (e.g., 'e2e4' or 'e7e8q' for promotion):");

        List<Framework.Chess.Move> legalMoves = getLegalMoves();

        while (true) {
            String input = scanner.nextLine().trim().toLowerCase();

            if (input.isEmpty()) {
                System.out.println("Please enter a move:");
                continue;
            }

            Framework.Chess.Move move = parseMove(input, legalMoves);
            if (move != null) {
                board.makeMove(move, false);
                return;
            } else {
                System.out.println("Invalid move. Legal moves:");
                for (Framework.Chess.Move m : legalMoves) {
                    System.out.print(MoveUtility.getMoveNameUCI(m) + " ");
                }
                System.out.println();
            }
        }
    }

    void botTurn() {
        printBoard();
        System.out.println("\nBot thinking...");
        
        API.Board apiBoard = new API.Board(board);
        Timer timer = new Timer(botTimeMs, botTimeMs, botTimeMs, incrementMs);
        
        long startTime = System.currentTimeMillis();
        API.Move botMove = bot.think(apiBoard, timer);
        long elapsedTime = (int)(System.currentTimeMillis() - startTime);
        
        botTimeMs = Math.max(0, botTimeMs - (int)elapsedTime + incrementMs);
        
        System.out.println("Bot plays: " + MoveUtility.getMoveNameUCI(new Framework.Chess.Move(botMove.rawValue())));
        board.makeMove(new Framework.Chess.Move(botMove.rawValue()), false);
    }

    List<Framework.Chess.Move> getLegalMoves() {
        Framework.Chess.Move[] moves = moveGenerator.generateMoves(board);
        List<Framework.Chess.Move> moveList = new ArrayList<>();
        for (Framework.Chess.Move m : moves) {
            moveList.add(new Framework.Chess.Move(m.value()));
        }
        return moveList;
    }

    Framework.Chess.Move parseMove(String input, List<Framework.Chess.Move> legalMoves) {
        for (Framework.Chess.Move move : legalMoves) {
            String uci = MoveUtility.getMoveNameUCI(move);
            if (uci.equals(input)) {
                return move;
            }
        }
        return null;
    }

    void printBoard() {
        System.out.println("\n  a b c d e f g h");
        for (int rank = 7; rank >= 0; rank--) {
            System.out.print((rank + 1) + " ");
            for (int file = 0; file < 8; file++) {
                int squareIndex = rank * 8 + file;
                int piece = board.square[squareIndex];
                System.out.print(getPieceChar(piece) + " ");
            }
            System.out.println(rank + 1);
        }
        System.out.println("  a b c d e f g h");
    }

    String getPieceChar(int piece) {
        int pieceType = PieceHelper.pieceType(piece);
        boolean isWhite = PieceHelper.isWhite(piece);
        char c;
        switch (pieceType) {
            case PieceHelper.Pawn: c = 'P'; break;
            case PieceHelper.Knight: c = 'N'; break;
            case PieceHelper.Bishop: c = 'B'; break;
            case PieceHelper.Rook: c = 'R'; break;
            case PieceHelper.Queen: c = 'Q'; break;
            case PieceHelper.King: c = 'K'; break;
            default: return ".";
        }
        return String.valueOf(isWhite ? c : Character.toLowerCase(c));
    }

    String formatTime(int milliseconds) {
        int minutes = milliseconds / 60000;
        int seconds = (milliseconds % 60000) / 1000;
        return String.format("%d:%02d", minutes, seconds);
    }
}
