package edu.farmingdale.csc311capstone;

import javafx.geometry.VPos;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.Text;
import javafx.scene.text.TextAlignment;

import java.util.ArrayList;
import java.util.List;

/**
 * Draws a {@link CheatTerminal} as a green-on-black terminal window in the middle of a canvas.
 * The game calls {@link #draw} every frame while its terminal is open.
 */
public final class TerminalScreen {

    private static final Color BACKDROP = Color.rgb(0, 0, 0, 0.72);
    private static final Color WINDOW = Color.web("#040904");
    private static final Color GREEN = Color.web("#33ff66");
    private static final Color DIM_GREEN = Color.web("#1d9a45");
    private static final Color BRIGHT = Color.web("#c8ffd6");
    private static final Color RED = Color.web("#ff5c5c");
    private static final long BLINK_NS = 500_000_000L;

    private TerminalScreen() { }

    /**
     * @param font the game's pixel font; everything is sized from it
     * @param now  the frame time, for the blinking cursor
     */
    public static void draw(GraphicsContext g, CheatTerminal terminal, double w, double h, Font font, long now) {
        double size = font.getSize();
        double lineH = Math.round(size * 1.9);
        double pad = Math.round(size * 1.2);
        double boxW = Math.round(w * 0.9);
        double textW = boxW - 2 * pad;

        // what to print, each line wrapped to fit, with its color
        List<String> lines = new ArrayList<>();
        List<Color> colors = new ArrayList<>();
        for (String line : CheatTerminal.HEADER) {
            add(lines, colors, line, DIM_GREEN, font, textW);
        }
        add(lines, colors, "", GREEN, font, textW);
        List<String> output = terminal.output();
        for (int i = 0; i < output.size(); i++) {
            String line = output.get(i);
            boolean latest = i == output.size() - 1;
            Color color = !latest ? GREEN : line.equals("INVALID CODE") ? RED : BRIGHT;
            add(lines, colors, line, color, font, textW);
        }
        boolean cursorOn = (now / BLINK_NS) % 2 == 0;
        String typed = terminal.typedText();
        add(lines, colors, "> " + typed + (typed.isEmpty() ? "" : " ") + (cursorOn ? "_" : ""), GREEN, font, textW);

        double barH = lineH;
        double boxH = barH + pad + lines.size() * lineH + pad * 0.5;
        double x = Math.round((w - boxW) / 2);
        double y = Math.round((h - boxH) / 2);

        g.save();
        g.setFill(BACKDROP);
        g.fillRect(0, 0, w, h);

        g.setFill(WINDOW);
        g.fillRect(x, y, boxW, boxH);
        g.setStroke(GREEN);
        g.setLineWidth(2);
        g.strokeRect(x + 1, y + 1, boxW - 2, boxH - 2);

        // title bar
        g.setFill(GREEN);
        g.fillRect(x, y, boxW, barH);
        g.setFont(font);
        g.setTextBaseline(VPos.CENTER);
        g.setTextAlign(TextAlignment.LEFT);
        g.setFill(WINDOW);
        g.fillText("TERMINAL", x + pad, y + barH / 2);
        g.setTextAlign(TextAlignment.RIGHT);
        g.fillText("X", x + boxW - pad, y + barH / 2);

        g.setTextAlign(TextAlignment.LEFT);
        double ty = y + barH + pad + lineH / 2;
        for (int i = 0; i < lines.size(); i++) {
            g.setFill(colors.get(i));
            g.fillText(lines.get(i), x + pad, ty);
            ty += lineH;
        }
        g.restore();
    }

    /** Adds a line, broken at spaces into as many lines as it needs to fit maxWidth. */
    private static void add(List<String> lines, List<Color> colors, String text, Color color, Font font, double maxWidth) {
        String current = "";
        for (String word : text.split(" ", -1)) {
            String attempt = current.isEmpty() ? word : current + " " + word;
            if (!current.isEmpty() && width(attempt, font) > maxWidth) {
                lines.add(current);
                colors.add(color);
                current = word;
            } else {
                current = attempt;
            }
        }
        lines.add(current);
        colors.add(color);
    }

    private static double width(String text, Font font) {
        Text measure = new Text(text);
        measure.setFont(font);
        return measure.getLayoutBounds().getWidth();
    }
}
