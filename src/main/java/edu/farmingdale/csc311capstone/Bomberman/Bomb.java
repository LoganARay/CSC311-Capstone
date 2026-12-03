package edu.farmingdale.csc311capstone.Bomberman;

public class Bomb {
    private int row;
    private int column;
    private double secondsRemaining = 2.0;

    public Bomb(int row, int column) {
        this(row,column,2.0);
    }

    public Bomb(int row,int column,double fuse) {
        if(!Double.isFinite(fuse)||fuse<=0)throw new IllegalArgumentException("Bomb fuse must be positive");
        this.row=row;this.column=column;this.secondsRemaining=fuse;
    }

    public void update(double elapsedSeconds) {
        secondsRemaining -= elapsedSeconds;
    }

    public double getSecondsRemaining() {
        return Math.max(0, secondsRemaining);
    }

    public boolean isReadyToExplode() {
        return secondsRemaining <= 0;
    }

    public int getRow() {
        return row;
    }

    public void setRow(int row) {
        this.row = row;
    }

    public int getColumn() {
        return column;
    }

    public void setColumn(int column) {
        this.column = column;
    }
}
