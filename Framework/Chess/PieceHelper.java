package Framework.Chess;

/**
 * Contains definitions for each piece type (represented as integers),
 * as well as various helper functions for dealing with pieces.
 */
public class PieceHelper {
    
    // Piece Types
    public static final int None = 0;
    public static final int Pawn = 1;
    public static final int Knight = 2;
    public static final int Bishop = 3;
    public static final int Rook = 4;
    public static final int Queen = 5;
    public static final int King = 6;

    // Piece Colours
    public static final int White = 0;
    public static final int Black = 8;

    // Pieces
    public static final int WhitePawn = Pawn | White; // 1
    public static final int WhiteKnight = Knight | White; // 2
    public static final int WhiteBishop = Bishop | White; // 3
    public static final int WhiteRook = Rook | White; // 4
    public static final int WhiteQueen = Queen | White; // 5
    public static final int WhiteKing = King | White; // 6

    public static final int BlackPawn = Pawn | Black; // 9
    public static final int BlackKnight = Knight | Black; // 10
    public static final int BlackBishop = Bishop | Black; // 11
    public static final int BlackRook = Rook | Black; // 12
    public static final int BlackQueen = Queen | Black; // 13
    public static final int BlackKing = King | Black; // 14

    public static final int MaxPieceIndex = BlackKing;

    public static final int[] PieceIndices = {
        WhitePawn, WhiteKnight, WhiteBishop, WhiteRook, WhiteQueen, WhiteKing,
        BlackPawn, BlackKnight, BlackBishop, BlackRook, BlackQueen, BlackKing
    };

    // Bit Masks
    static final int typeMask = 0b0111;
    static final int colourMask = 0b1000;

    public static int makePiece(int pieceType, int pieceColour) {
        return pieceType | pieceColour;
    }

    public static int makePiece(int pieceType, boolean pieceIsWhite) {
        return makePiece(pieceType, pieceIsWhite ? White : Black);
    }

    // Returns true if given piece matches the given colour. If piece is of type 'none', result will always be false.
    public static boolean isColour(int piece, int colour) {
        return (piece & colourMask) == colour && piece != 0;
    }

    public static boolean isWhite(int piece) {
        return isColour(piece, White);
    }

    public static int pieceColour(int piece) {
        return piece & colourMask;
    }

    public static int pieceType(int piece) {
        return piece & typeMask;
    }

    // Rook or Queen
    public static boolean isOrthogonalSlider(int piece) {
        int type = pieceType(piece);
        return type == Queen || type == Rook;
    }

    // Bishop or Queen
    public static boolean isDiagonalSlider(int piece) {
        int type = pieceType(piece);
        return type == Queen || type == Bishop;
    }

    // Bishop, Rook, or Queen
    public static boolean isSlidingPiece(int piece) {
        int type = pieceType(piece);
        return type == Queen || type == Bishop || type == Rook;
    }

}
