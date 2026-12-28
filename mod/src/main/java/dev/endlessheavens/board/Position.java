package dev.endlessheavens.board;

import java.util.List;

/** A board and whose turn it is. Positions never change; a move leads to a new one. */
public abstract class Position {
    public static final int FIRST = 0, SECOND = 1, DRAW = 2;
    /** 0 is an empty place. What the other numbers mean, the game decides. */
    public final byte[] cells;
    /** Who moves next: 0 or 1. */
    public final int turn;

    protected Position(byte[] cells, int turn) {
        this.cells = cells;
        this.turn = turn;
    }

    public abstract List<Integer> moves();
    /** The move must be one of moves(). */
    public abstract Position play(int move);
    /** Who has won, DRAW, or -1 while the game goes on. */
    public abstract int winner();

    public boolean allows(int move) { return winner() < 0 && moves().contains(move); }
}
