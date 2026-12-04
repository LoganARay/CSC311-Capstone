package edu.farmingdale.csc311capstone.SpaceInvaders.extermination;

import static edu.farmingdale.csc311capstone.SpaceInvaders.extermination.Extermination.*;

/** How a group's enemies fly together. */
public enum Formation {
    LINE,    // one after another along the path
    ROW,     // side by side
    COLUMN,  // one above the other
    V,       // a V pointing down, the first enemy at the tip
    GRID,    // a square block
    CIRCLE,  // a ring
    // Outlines and lines
    TRIANGLE,      // a triangle's outline, pointing up
    SQUARE,        // a hollow square
    DIAMOND,       // a hollow diamond
    STAR,          // a five-pointed star's outline
    HEART,         // a heart's outline
    X,             // two crossing diagonals
    PLUS,          // a row and a column crossing in the middle
    ARROW_UP,      // an upside-down V, tip at the top
    DIAGONAL_DOWN, // a straight line from top left to bottom right
    DIAGONAL_UP,   // a straight line from bottom left to top right
    // Curves
    ARC,           // a curve like a smile (a U)
    ARCH,          // a curve like a rainbow (an upside-down U)
    WAVE,          // a row that waves up and down
    S_CURVE,       // a column that waves left and right
    SPIRAL         // winding out from the middle
}
