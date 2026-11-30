package edu.farmingdale.csc311capstone.Bomberman;
import org.junit.jupiter.api.*;
import javafx.scene.image.Image;
import javafx.scene.input.KeyCode;
import static org.junit.jupiter.api.Assertions.*;
class PlayerSpritesTest {
    @BeforeAll static void graphics() { GraphicsTestSupport.initialize(); }
    @Test void allDirectionalFramesMatchTheSuppliedSheetWithoutResampling() {
        var sheet = new Image(getClass().getResource("/edu/farmingdale/csc311capstone/BombermanArt/player_2frame_walk.png").toExternalForm());
        var directions = new KeyCode[]{KeyCode.DOWN, KeyCode.LEFT, KeyCode.RIGHT, KeyCode.UP};
        for (int direction = 0; direction < 4; direction++) for (int step = 0; step < 2; step++) {
            var frame = PlayerSprites.frame(directions[direction], step);
            assertEquals(32, frame.getWidth()); assertEquals(32, frame.getHeight());
            for (int y = 0; y < 32; y++) for (int x = 0; x < 32; x++)
                assertEquals(sheet.getPixelReader().getArgb((direction * 2 + step) * 32 + x, y), frame.getPixelReader().getArgb(x, y));
            assertSame(frame, PlayerSprites.frame(directions[direction], step));
        }
    }
    @Test void invalidWalkFrameIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> PlayerSprites.frame(KeyCode.DOWN, 2));
        assertThrows(IllegalArgumentException.class, () -> PlayerSprites.frame(KeyCode.DOWN, -1));
    }
}
