package edu.farmingdale.csc311capstone.SpaceInvaders.extermination;

import static edu.farmingdale.csc311capstone.SpaceInvaders.extermination.Extermination.*;

/**
 * When a wave starts: after the previous wave is cleared (or after it starts), plus a wait.
 * The first wave waits from the start of the level.
 */
public final class Wave {
    private boolean afterCleared = true;
    private double wait = 2;
    /** True when clearing this wave drops a bomb from the top of the screen. */
    private boolean dropsBomb = false;

    public boolean isDropsBomb() {
        return dropsBomb;
    }

    public void setDropsBomb(boolean dropsBomb) {
        this.dropsBomb = dropsBomb;
    }

    public boolean isAfterCleared() {
        return afterCleared;
    }

    public void setAfterCleared(boolean afterCleared) {
        this.afterCleared = afterCleared;
    }

    public double getWait() {
        return wait;
    }

    /** Sets the wait in seconds, kept between 0 and MAX_WAVE_WAIT. */
    public void setWait(double seconds) {
        wait = Math.max(0, Math.min(MAX_WAVE_WAIT, seconds));
    }
}
