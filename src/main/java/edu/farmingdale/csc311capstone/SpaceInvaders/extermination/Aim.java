package edu.farmingdale.csc311capstone.SpaceInvaders.extermination;

/** Where a phase shoots. */
public enum Aim {
    PLAYER,  // at the player, every shot
    ONCE,    // at the player on the phase's first shot, then keeps that direction
    FIXED    // always the phase's direction, whatever the player does
}
