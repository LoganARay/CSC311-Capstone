package edu.farmingdale.csc311capstone.SpaceInvaders.graphics;

import static edu.farmingdale.csc311capstone.SpaceInvaders.graphics.Sprites.loadImage;

/**
 * Stage backgrounds. Each stage picks one from STAGE_BACKGROUNDS (null = plain black).
 * Bottom: the back and star pictures, each followed by a left-right flipped copy so the loop is twice as
 * long (the planet shows up on the other side), crawling down slowly. Props (planets, asteroids) drift a
 * bit faster. Top: big glowing stars that move slightly faster than the bottom, for depth. Passers: things
 * that go by every so often. Scrolling follows the level clock, so it stops whenever the game stops.
 * Art: ansimuz's Space Background (CC0) and Foozle's Void Environment Pack (CC0).
 */
public final class StageBackground {
    public javafx.scene.image.Image back, stars;
    public double backSpeed, starSpeed;                     // screen pixels per second
    public Object[][] props = {};                           // {picture, x, start y, speed}
    public Object[][] top = {};                             // {strip, frames, x, y in the top strip, scale}
    public double topLength = 1400, topSpeed;               // the top strip's height (it repeats) and speed
    public Object[][] passers = {};                         // {strip, frames, x, first time s, speed, every s, scale}

    public static final StageBackground BLUE_SPACE = new StageBackground();
    static {
        BLUE_SPACE.back = loadImage("bg_blue_back.png");
        BLUE_SPACE.backSpeed = 15;
        BLUE_SPACE.stars = loadImage("bg_blue_stars.png");
        BLUE_SPACE.starSpeed = 30;
        BLUE_SPACE.props = new Object[][]{
                {loadImage("bg_planet_big.png"), 60.0, 0.0, 38.0},
                {loadImage("bg_planet_small.png"), 470.0, 300.0, 34.0},
                {loadImage("bg_asteroid_1.png"), 400.0, 150.0, 68.0},
                {loadImage("bg_asteroid_2.png"), 230.0, 520.0, 80.0}};
        BLUE_SPACE.top = new Object[][]{
                {loadImage("bg_big_star.png"), 9, 330.0, 0.0, 1.0},
                {loadImage("bg_big_star_2.png"), 9, 40.0, 800.0, 1.0}};
        BLUE_SPACE.topSpeed = 24;
        BLUE_SPACE.passers = new Object[][]{
                {loadImage("bg_rotary_star.png"), 9, 380.0, 4.0, 50.0, 25.0, 1.5},
                {loadImage("bg_black_hole.png"), 9, 90.0, 14.0, 40.0, 25.0, 1.5}};
    }
}
