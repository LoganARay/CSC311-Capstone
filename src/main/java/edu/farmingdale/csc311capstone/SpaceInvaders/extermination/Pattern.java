package edu.farmingdale.csc311capstone.SpaceInvaders.extermination;

import static edu.farmingdale.csc311capstone.SpaceInvaders.extermination.Extermination.*;

/** The shapes an enemy's shot can take. */
public enum Pattern {
    NONE,    // doesn't shoot
    AIMED,   // straight at the player; more bullets make a quick line of them
    FAN,     // bullets spread evenly over an angle, centred on the player
    RING,    // a full circle of bullets
    SPIRAL,  // a circle that turns a little after every shot
    RANDOM,  // bullets sprayed at random angles within the spread, toward the player
    LASER,   // beams (fanned out by the spread; 360 spreads them evenly all around): a warning line, then the beam
    WALL     // a straight line of bullets side by side, all flying the same way
}
