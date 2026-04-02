package Framework.Chess;

import java.util.*;

public class RepetitionTable {
    final long[] hashes;
    final int[] startIndices;
    int count;

    public RepetitionTable() {
        final int size = 1024;
        hashes = new long[size - 1];
        startIndices = new int[size];
    }

    public void init(Board board) {
        // Reverse the stack into array
        Stack<Long> history = board.repetitionPositionHistory;
        count = history.size();
        
        for (int i = 0; i < count; i++) {
            // Get element from bottom of stack (index i in reversed order)
            hashes[i] = history.get(i);
            startIndices[i] = 0;
        }
        startIndices[count] = 0;
    }

    public void push(long hash, boolean reset) {
        // Check bounds just in case
        if (count < hashes.length) {
            hashes[count] = hash;
            startIndices[count + 1] = reset ? count : startIndices[count];
            count++;
        }
    }

    public void tryPop() {
        count = Math.max(0, count - 1);
    }

    public boolean contains(long h) {
        int s = startIndices[count];
        // up to count-1 so that curr position is not counted
        for (int i = s; i < count - 1; i++) {
            if (hashes[i] == h) {
                return true;
            }
        }
        return false;
    }
}
