package edu.farmingdale.csc311capstone.Tetris;

public class T_Spin{
    private int[] pieceCord;
    private boolean t_spun;

    public T_Spin(int[] pieceCord, boolean t_spun) {
        this.pieceCord = pieceCord;
        this.t_spun = t_spun;
    }

    public int[] getPieceCord() {
        return pieceCord;
    }

    public void setPieceCord(int[] pieceCord) {
        this.pieceCord = pieceCord;
    }

    public boolean isT_spun() {
        return t_spun;
    }

    public void setT_spun(boolean t_spun) {
        this.t_spun = t_spun;
    }
}
