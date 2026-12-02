package edu.farmingdale.csc311capstone.Bomberman;
import org.junit.jupiter.api.*;
import javafx.scene.image.Image;
import static org.junit.jupiter.api.Assertions.*;
class BombSpritesTest {
    @BeforeAll static void graphics() { GraphicsTestSupport.initialize(); }
    private void matches(Image frame, String name, int offset) {
        var sheet = new Image(getClass().getResource("/edu/farmingdale/csc311capstone/BombermanArt/" + name + ".png").toExternalForm());
        assertEquals(32, frame.getWidth()); assertEquals(32, frame.getHeight());
        for (int y = 0; y < 32; y++) for (int x = 0; x < 32; x++)
            assertEquals(sheet.getPixelReader().getArgb(offset * 32 + x, y), frame.getPixelReader().getArgb(x, y));
    }
    @Test void bombFlashFramesPreserveTheirPixelsAndExistingTiming() {
        matches(BombSprites.bomb(2), "bomb_flash", 0);
        matches(BombSprites.bomb(1.75), "bomb_flash", 1);
        assertSame(BombSprites.bomb(2), BombSprites.bomb(1));
        assertSame(BombSprites.bomb(1.75), BombSprites.bomb(.9));
    }
    @Test void explosionFramesCoverTheWholeBlastAndClampAtItsEnds() {
        matches(BombSprites.blast(.4, .4), "explosion_3frame", 0);
        matches(BombSprites.blast(.2, .4), "explosion_3frame", 1);
        matches(BombSprites.blast(0, .4), "explosion_3frame", 2);
        assertSame(BombSprites.blast(0, .4), BombSprites.blast(-1, .4));
        assertSame(BombSprites.blast(.4, .4), BombSprites.blast(1, .4));
        assertSame(BombSprites.blast(.2, .4), BombSprites.blast(.1, .2));
    }
}
