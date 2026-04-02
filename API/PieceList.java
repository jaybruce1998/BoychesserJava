package API;

import java.util.Iterator;
import java.util.ArrayList;
import java.util.List;

/**
 * A special list for storing pieces of a particular type and colour.
 */
public final class PieceList implements Iterable<Piece> {
    
    final Framework.Chess.PieceList list;
    final Board board;

    public int count() {
        return list.getCount();
    }

    public Piece getPiece(int index) {
        return get(index);
    }

    public PieceList(Framework.Chess.PieceList list, Board board, int piece) {
        this.board = board;
        this.list = list;
    }

    public Piece get(int index) {
        return board.getPiece(new Square(list.get(index)));
    }

    @Override
    public Iterator<Piece> iterator() {
        List<Piece> pieces = new ArrayList<>();
        for (int i = 0; i < count(); i++) {
            pieces.add(getPiece(i));
        }
        return pieces.iterator();
    }

    public Piece[] toArray() {
        Piece[] pieces = new Piece[count()];
        for (int i = 0; i < count(); i++) {
            pieces[i] = getPiece(i);
        }
        return pieces;
    }
}
