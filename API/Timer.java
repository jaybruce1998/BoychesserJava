package API;

/**
 * Timer for tracking time during a chess game.
 * Refactored for Java compatibility with proper documentation.
 */
public final class Timer {
    
    /**
     * Amount of time elapsed since the current player started thinking (in milliseconds)
     */
    public int millisecondsElapsedThisTurn() {
        return (int) (System.currentTimeMillis() - startTime);
    }

    /**
     * Amount of time left on the clock for the current player (in milliseconds)
     */
    public int millisecondsRemaining() {
        return Math.max(0, millisRemainingAtStartOfTurn - millisecondsElapsedThisTurn());
    }
    
    private final long startTime;
    private final int millisRemainingAtStartOfTurn;

    /**
     * Creates a timer with the specified remaining time in milliseconds.
     */
    public Timer(int millisRemaining) {
        this.millisRemainingAtStartOfTurn = millisRemaining;
        this.startTime = System.currentTimeMillis();
    }

    /**
     * Creates a timer with more detailed time settings.
     * Note: Some parameters are accepted for API compatibility but may not be fully used.
     */
    public Timer(int remainingMs, int opponentRemainingMs, int startingMs, int incrementMs) {
        this.millisRemainingAtStartOfTurn = remainingMs;
        this.startTime = System.currentTimeMillis();
    }
}
