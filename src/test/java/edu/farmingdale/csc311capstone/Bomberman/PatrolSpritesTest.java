package edu.farmingdale.csc311capstone.Bomberman;
import org.junit.jupiter.api.*;
import javafx.scene.image.Image;
import static org.junit.jupiter.api.Assertions.*;
class PatrolSpritesTest {
    @BeforeAll static void graphics() { GraphicsTestSupport.initialize(); }
    @Test void everyPatrolFrameMatchesItsOriginalSheetExactly() {
        String[] names = {"enemy_mossling", "enemy_duskbat", "enemy_ember"};
        for (int level = 1; level <= 3; level++) {
            var sheet = new Image(getClass().getResource("/edu/farmingdale/csc311capstone/BombermanArt/" + names[level - 1] + ".png").toExternalForm());
            for (int step = 0; step < 2; step++) {
                var frame = PatrolSprites.frame(level, step);
                assertEquals(32, frame.getWidth()); assertEquals(32, frame.getHeight());
                for (int y = 0; y < 32; y++) for (int x = 0; x < 32; x++)
                    assertEquals(sheet.getPixelReader().getArgb(step * 32 + x, y), frame.getPixelReader().getArgb(x, y));
            }
        }
    }
    @Test void framesAreCachedAndSpeciesAreKeptSeparate() {
        assertSame(PatrolSprites.frame(1, 0), PatrolSprites.frame(1, 0));
        assertNotSame(PatrolSprites.frame(1, 0), PatrolSprites.frame(2, 0));
        assertNotSame(PatrolSprites.frame(2, 0), PatrolSprites.frame(3, 0));
        assertNotSame(PatrolSprites.frame(1, 0), PatrolSprites.frame(1, 1));
    }
}
