package edu.farmingdale.csc311capstone.Bomberman;
import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;
class TerrainTilesTest {
    @BeforeAll static void graphics() { GraphicsTestSupport.initialize(); }
    @Test void eachMaterialIsCachedAtItsNativeTileSize() {
        for (int kind : new int[]{GameMap.EMPTY, GameMap.WALL, GameMap.BLOCK}) {
            var image = TerrainTiles.tile(kind);
            assertEquals(32, image.getWidth()); assertEquals(32, image.getHeight());
            assertFalse(image.isError()); assertNotNull(image.getPixelReader());
            assertSame(image, TerrainTiles.tile(kind));
        }
    }
    @Test void permanentAndDestructibleBlocksHaveDifferentMaterialImages() {
        assertNotSame(TerrainTiles.tile(GameMap.WALL), TerrainTiles.tile(GameMap.BLOCK));
        assertNotSame(TerrainTiles.tile(GameMap.EMPTY), TerrainTiles.tile(GameMap.WALL));
    }
}
