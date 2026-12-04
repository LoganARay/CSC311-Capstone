package edu.farmingdale.csc311capstone.SpaceInvaders.graphics;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;

import java.util.Map;

import static edu.farmingdale.csc311capstone.SpaceInvaders.graphics.Sprites.*;

/**
 * The blocky pixel letters used for the menus, titles and banners, and the yellow menu arrow.
 */
public final class PixelFont {
    private PixelFont() {
    }

    public static final Color MENU_ARROW = Color.YELLOW;
    /** 5x7 block patterns for the characters the menus and intro use. */
    public static final Map<Character, String[]> PIXEL_LETTERS = Map.ofEntries(
            Map.entry('A', new String[]{" ### ", "#   #", "#   #", "#####", "#   #", "#   #", "#   #"}),
            Map.entry('B', new String[]{"#### ", "#   #", "#   #", "#### ", "#   #", "#   #", "#### "}),
            Map.entry('C', new String[]{" ### ", "#   #", "#    ", "#    ", "#    ", "#   #", " ### "}),
            Map.entry('D', new String[]{"#### ", "#   #", "#   #", "#   #", "#   #", "#   #", "#### "}),
            Map.entry('E', new String[]{"#####", "#    ", "#    ", "#### ", "#    ", "#    ", "#####"}),
            Map.entry('F', new String[]{"#####", "#    ", "#    ", "#### ", "#    ", "#    ", "#    "}),
            Map.entry('G', new String[]{" ### ", "#   #", "#    ", "# ###", "#   #", "#   #", " ####"}),
            Map.entry('I', new String[]{"#####", "  #  ", "  #  ", "  #  ", "  #  ", "  #  ", "#####"}),
            Map.entry('K', new String[]{"#   #", "#  # ", "# #  ", "##   ", "# #  ", "#  # ", "#   #"}),
            Map.entry('L', new String[]{"#    ", "#    ", "#    ", "#    ", "#    ", "#    ", "#####"}),
            Map.entry('M', new String[]{"#   #", "## ##", "# # #", "# # #", "#   #", "#   #", "#   #"}),
            Map.entry('N', new String[]{"#   #", "##  #", "# # #", "#  ##", "#   #", "#   #", "#   #"}),
            Map.entry('O', new String[]{" ### ", "#   #", "#   #", "#   #", "#   #", "#   #", " ### "}),
            Map.entry('P', new String[]{"#### ", "#   #", "#   #", "#### ", "#    ", "#    ", "#    "}),
            Map.entry('R', new String[]{"#### ", "#   #", "#   #", "#### ", "# #  ", "#  # ", "#   #"}),
            Map.entry('S', new String[]{" ####", "#    ", "#    ", " ### ", "    #", "    #", "#### "}),
            Map.entry('T', new String[]{"#####", "  #  ", "  #  ", "  #  ", "  #  ", "  #  ", "  #  "}),
            Map.entry('U', new String[]{"#   #", "#   #", "#   #", "#   #", "#   #", "#   #", " ### "}),
            Map.entry('V', new String[]{"#   #", "#   #", "#   #", "#   #", "#   #", " # # ", "  #  "}),
            Map.entry('X', new String[]{"#   #", "#   #", " # # ", "  #  ", " # # ", "#   #", "#   #"}),
            Map.entry('Y', new String[]{"#   #", "#   #", " # # ", "  #  ", "  #  ", "  #  ", "  #  "}),
            Map.entry('0', new String[]{" ### ", "#   #", "#  ##", "# # #", "##  #", "#   #", " ### "}),
            Map.entry('1', new String[]{"  #  ", " ##  ", "  #  ", "  #  ", "  #  ", "  #  ", " ### "}),
            Map.entry('2', new String[]{" ### ", "#   #", "    #", "   # ", "  #  ", " #   ", "#####"}),
            Map.entry('3', new String[]{"#####", "    #", "   # ", "  ## ", "    #", "#   #", " ### "}),
            Map.entry('=', new String[]{"     ", "     ", "#####", "     ", "#####", "     ", "     "}),
            Map.entry('?', new String[]{" ### ", "#   #", "    #", "   # ", "  #  ", "     ", "  #  "}),
            Map.entry('H', new String[]{"#   #", "#   #", "#   #", "#####", "#   #", "#   #", "#   #"}),
            Map.entry('J', new String[]{"  ###", "   # ", "   # ", "   # ", "   # ", "#  # ", " ##  "}),
            Map.entry('Q', new String[]{" ### ", "#   #", "#   #", "#   #", "# # #", "#  # ", " ## #"}),
            Map.entry('W', new String[]{"#   #", "#   #", "#   #", "# # #", "# # #", "## ##", "#   #"}),
            Map.entry('Z', new String[]{"#####", "    #", "   # ", "  #  ", " #   ", "#    ", "#####"}),
            Map.entry('4', new String[]{"   # ", "  ## ", " # # ", "#  # ", "#####", "   # ", "   # "}),
            Map.entry('5', new String[]{"#####", "#    ", "#### ", "    #", "    #", "#   #", " ### "}),
            Map.entry('6', new String[]{"  ## ", " #   ", "#    ", "#### ", "#   #", "#   #", " ### "}),
            Map.entry('7', new String[]{"#####", "    #", "   # ", "  #  ", " #   ", " #   ", " #   "}),
            Map.entry('8', new String[]{" ### ", "#   #", "#   #", " ### ", "#   #", "#   #", " ### "}),
            Map.entry('9', new String[]{" ### ", "#   #", "#   #", " ####", "    #", "   # ", " ##  "}),
            Map.entry('.', new String[]{"     ", "     ", "     ", "     ", "     ", " ##  ", " ##  "}),
            Map.entry('-', new String[]{"     ", "     ", "     ", "#####", "     ", "     ", "     "}),
            Map.entry('!', new String[]{"  #  ", "  #  ", "  #  ", "  #  ", "  #  ", "     ", "  #  "}),
            Map.entry(':', new String[]{"     ", " ##  ", " ##  ", "     ", " ##  ", " ##  ", "     "})
    );

    /** Draws text as blocky 5x7 letters, each block scale pixels wide, with the top-left corner at (x, y). */
    public static void drawPixelText(GraphicsContext g, String text, double x, double y, double scale) {
        for (int i = 0; i < text.length(); i++) {
            String[] glyph = PIXEL_LETTERS.get(text.charAt(i));
            if (glyph == null) {
                continue; // spaces and letters without a pattern are left blank
            }
            double left = x + i * 6 * scale;
            for (int row = 0; row < glyph.length; row++) {
                for (int col = 0; col < glyph[row].length(); col++) {
                    if (glyph[row].charAt(col) == '#') {
                        g.fillRect(left + col * scale, y + row * scale, scale, scale);
                    }
                }
            }
        }
    }

    /** Width of text drawn with {@link #drawPixelText}: 5 blocks per letter plus a 1-block gap. */
    public static double pixelTextWidth(String text, double scale) {
        return (text.length() * 6 - 1) * scale;
    }

    public static void drawPixelTextCentered(GraphicsContext g, String text, double y, double scale) {
        drawPixelText(g, text, (g.getCanvas().getWidth() - pixelTextWidth(text, scale)) / 2, y, scale);
    }

    public static void drawMenuArrow(GraphicsContext g, double x, double y, double scale) {
        g.setFill(MENU_ARROW);
        int[] rowLengths = {1, 2, 3, 4, 3, 2, 1};
        for (int row = 0; row < rowLengths.length; row++) {
            g.fillRect(x, y + row * scale, rowLengths[row] * scale, scale);
        }
    }
}
