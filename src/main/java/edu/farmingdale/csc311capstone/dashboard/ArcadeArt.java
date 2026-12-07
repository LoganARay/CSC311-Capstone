package edu.farmingdale.csc311capstone.dashboard;

import javafx.scene.canvas.*;
import javafx.scene.layout.Region;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.TextAlignment;

/** Original resolution-independent pixel illustrations drawn locally, without screenshot crops. */
public final class ArcadeArt extends Region {
    private static final Font PIXEL_FONT =
            Font.loadFont(
                    ArcadeArt.class
                            .getResource(
                                    "/edu/farmingdale/csc311capstone/SnakeFonts/PressStart2P-Regular.ttf")
                            .toExternalForm(),
                    13);
    private static final Color BACKGROUND = Color.web("#1a1c33");

    static void loadPixelFont() {
        // Initializing ArcadeArt registers the bundled Press Start 2P face with JavaFX CSS.
    }

    private final Canvas canvas = new Canvas();
    private final String kind;

    public ArcadeArt(String kind) {
        this.kind = kind;
        getChildren().add(canvas);
        setMinSize(0, 0);
        setPrefSize(480, kind.equals("cabinet") ? 500 : 180);
        setMouseTransparent(true);
        setAccessibleText(kind + " pixel illustration");
    }

    @Override
    protected void layoutChildren() {
        if (canvas.getWidth() == getWidth() && canvas.getHeight() == getHeight()) return;
        canvas.setWidth(getWidth());
        canvas.setHeight(getHeight());
        GraphicsContext g = canvas.getGraphicsContext2D();
        g.setFill(BACKGROUND);
        g.fillRect(0, 0, getWidth(), getHeight());
        double baseHeight = kind.equals("cabinet") ? 500 : 180;
        double scale = Math.min(getWidth() / 480, getHeight() / baseHeight);
        g.save();
        g.translate((getWidth() - 480 * scale) / 2, (getHeight() - baseHeight * scale) / 2);
        g.scale(scale, scale);
        if (kind.equals("cabinet")) cabinet(g);
        else if (kind.equals("featured")) featured(g);
        else draw(g);
        g.restore();
    }

    private void draw(GraphicsContext g) {
        g.setFill(BACKGROUND);
        g.fillRect(0, 0, 480, 180);
        g.setStroke(Color.web(kind.equals("snake") ? "#1e4c3c" : "#2b2841", .6));
        g.setLineWidth(1);
        for (int x = 0; x < 480; x += 24) g.strokeLine(x, 0, x, 180);
        for (int y = 0; y < 180; y += 24) g.strokeLine(0, y, 480, y);
        switch (kind) {
            case "moleminer" -> {
                for (int row = 0; row < 5; row++) {
                    for (int x = 0; x < 480; x += 40) {
                        if ((x < 130 || x > 345) || row == 0 || row == 4) {
                            block(g, x, 18 + row * 32, 39, 31, row % 2 == 0 ? "#6b574b" : "#554446");
                        }
                    }
                }
                sprite(g, new String[] {
                        "001111100", "011111110", "012111210", "111111111",
                        "111222111", "011222110", "001111100", "011010110"
                }, 181, 50, 11, "#b9926a");
                block(g, 315, 118, 24, 12, "#d3b670");
                block(g, 331, 77, 10, 46, "#aa9ac4");
            }
            case "pong" -> {
                g.setFill(Color.web("#cacae1"));
                for (int y = 4; y < 180; y += 23) g.fillRect(237, y, 4, 12);
                block(g, 74, 35, 12, 105, "#86b7b4");
                block(g, 388, 59, 12, 90, "#c088a7");
                g.setFill(Color.web("#86b7b4", .12));
                g.fillRect(64, 30, 32, 115);
                g.setFill(Color.web("#c088a7", .12));
                g.fillRect(378, 54, 32, 100);
                sprite(g, new String[] {"0110", "1111", "1111", "0110"}, 281, 57, 5, "#fafaff");
                g.setFill(Color.web("#ffffff", .12));
                g.fillRect(262, 61, 11, 11);
            }
            case "pacman" -> {
                g.setStroke(Color.web("#5d6189"));
                g.setLineWidth(6);
                g.strokePolyline(
                        new double[] {0, 100, 75, 75, 150, 150, 345, 345, 480},
                        new double[] {22, 22, 22, 6, 6, 22, 22, 4, 4},
                        9);
                g.strokePolyline(
                        new double[] {0, 75, 75, 180, 180, 290, 290, 480},
                        new double[] {156, 156, 174, 174, 150, 150, 171, 171},
                        8);
                g.strokePolyline(
                        new double[] {430, 430, 365, 365}, new double[] {180, 120, 120, 99}, 4);
                for (int x = 195; x < 460; x += 34) {
                    g.setFill(Color.web("#d0b981"));
                    g.fillRect(x, 67, 6, 6);
                }
                pac(g, 104, 39, 90);
                ghost(g, 280, 81, 5, "#c088a7");
                ghost(g, 348, 81, 5, "#86b7b4");
                ghost(g, 416, 81, 5, "#aa9ac4");
                for (int x = 22; x < 450; x += 58) {
                    g.setFill(Color.web("#d3b670"));
                    g.fillRect(x, 128, 5, 5);
                }
            }
            case "tetris" -> {
                tet(g, 75, 139, 22, "#86b7b4", new int[][] {{0, 0}, {1, 0}, {2, 0}, {3, 0}});
                tet(g, 120, 95, 22, "#aa9ac4", new int[][] {{0, 1}, {1, 0}, {1, 1}, {2, 0}});
                tet(g, 252, 22, 22, "#d3b670", new int[][] {{0, 0}, {0, 1}, {0, 2}, {1, 2}});
                tet(g, 296, 116, 22, "#c088a7", new int[][] {{0, 1}, {1, 0}, {1, 1}, {2, 0}});
                g.setFill(Color.web("#aa9ac4", .08));
                g.fillRect(186, 11, 42, 65);
            }
            case "snake" -> {
                int[][] body = {
                    {75, 135}, {99, 135}, {99, 111}, {123, 111}, {147, 111}, {171, 111}, {195, 111},
                    {219, 111}, {243, 111}, {243, 87}, {243, 63}, {267, 63}, {291, 63}
                };
                for (int[] b : body) block(g, b[0], b[1], 25, 25, "#a8b079");
                g.setFill(Color.web("#20441e"));
                g.fillRect(303, 67, 5, 5);
                g.fillRect(303, 79, 5, 5);
                sprite(
                        g,
                        new String[] {"001100", "011110", "111111", "111111", "011110", "001100"},
                        367,
                        82,
                        7,
                        "#b87c8a");
                block(g, 385, 69, 7, 18, "#87a073");
                block(g, 392, 64, 14, 7, "#86b7b4");
            }
            case "invaders" -> {
                stars(g, 180);
                for (int i = 0; i < 3; i++) alien(g, 89 + i * 113, 30, 5, "#aa9ac4");
                sprite(
                        g,
                        new String[] {
                            "00000100000",
                            "00001110000",
                            "00001110000",
                            "01111111110",
                            "11111111111",
                            "11111111111",
                            "11100000111"
                        },
                        208,
                        126,
                        5,
                        "#bccdff");
                block(g, 234, 95, 4, 16, "#d3b670");
            }
            case "blackjack" -> {
                g.save();
                g.translate(160, 86);
                g.rotate(-14);
                card(g, -47, -70, "A", "♠", "#19202f");
                g.restore();
                g.save();
                g.translate(282, 86);
                g.rotate(14);
                card(g, -47, -70, "K", "♥", "#a05d72");
                g.restore();
                chip(g, 85, 149, "#c088a7");
                chip(g, 380, 149, "#77acd2");
                chip(g, 76, 139, "#c088a7");
            }
            case "breakout" -> {
                String[] colors = {"#c088a7", "#86b7b4", "#d3b670"};
                for (int row = 0; row < 3; row++)
                    for (int col = 0; col < 9; col++)
                        if (row < 2 || col < 3 || col > 6)
                            block(g, 24 + col * 48, 15 + row * 23, 45, 19, colors[row]);
                block(g, 180, 154, 117, 12, "#aa9ac4");
                for (int i = 0; i < 4; i++) {
                    g.setFill(Color.web("#aa9ac4", .2 + i * .15));
                    g.fillRect(258 + i * 11, 129 - i * 11, 5, 5);
                }
                sprite(g, new String[] {"0110", "1111", "1111", "0110"}, 298, 83, 5, "#f2f2ff");
            }
            case "bomberman" -> {
                for (int x : new int[] {16, 400})
                    for (int y : new int[] {15, 100}) {
                        block(g, x, y, 62, 62, "#574c6c");
                        block(g, x + 7, y + 7, 18, 8, "#786a8b");
                    }
                sprite(
                        g,
                        new String[] {
                            "00003330000",
                            "00011111000",
                            "00111111100",
                            "00122222100",
                            "00124242100",
                            "00122222100",
                            "00011111000",
                            "03355555330",
                            "33355555333",
                            "00055555000",
                            "00011211000",
                            "00333033300",
                            "03333033330"
                        },
                        164,
                        18,
                        10,
                        "#f8eef9");
                g.setFill(Color.web("#3d4052"));
                g.fillOval(310, 93, 62, 62);
                g.setFill(Color.web("#5c6176"));
                g.fillRect(324, 101, 18, 13);
                g.setStroke(Color.web("#d9b480"));
                g.setLineWidth(5);
                g.strokePolyline(
                        new double[] {338, 338, 352, 358}, new double[] {95, 79, 71, 52}, 4);
                block(g, 348, 50, 24, 4, "#d3b670");
                block(g, 358, 40, 4, 24, "#d3b670");
            }
        }
        scanlines(g, 480, 180, .10);
    }

    private static void scanlines(GraphicsContext g, int width, int height, double opacity) {
        g.setFill(Color.rgb(8, 8, 17, opacity));
        for (int y = 2; y < height; y += 4) g.fillRect(0, y, width, 1);
    }

    private static void featured(GraphicsContext g) {
        stars(g, 170);
        for (int x = 0; x < 480; x += 8) {
            int ridge = (int) (26 * Math.sin(x * .026) + 13 * Math.sin(x * .07));
            int y = 148 + 4 * (ridge / 4);
            g.setFill(Color.web("#302f49"));
            g.fillRect(x, y, 8, 180 - y);
            g.setFill(Color.web("#4a4764"));
            g.fillRect(x, y, 8, 4);
        }
        for (int x = 170; x < 303; x += 18) block(g, x, 92, 5, 5, "#d3b670");
        pac(g, 56, 54, 107);
        ghost(g, 313, 62, 6, "#c088a7");
        ghost(g, 394, 45, 6, "#86b7b4");
        scanlines(g, 480, 180, .13);
    }

    private static void stars(GraphicsContext g, int height) {
        for (int i = 0; i < 32; i++) {
            g.setFill(Color.web(i % 3 == 0 ? "#d3b670" : "#cbc9eb", .7));
            g.fillRect((i * 137 + 17) % 470, (i * 73 + 11) % height, i % 4 == 0 ? 3 : 2, 2);
        }
    }

    private static void block(
            GraphicsContext g, double x, double y, double w, double h, String color) {
        Color c = Color.web(color);
        g.setFill(c);
        g.fillRect(x, y, w, h);
        g.setFill(c.interpolate(Color.WHITE, .3));
        g.fillRect(x + 2, y + 2, w - 4, 3);
        g.setFill(c.interpolate(Color.BLACK, .25));
        g.fillRect(x + 2, y + h - 4, w - 4, 3);
    }

    private static void sprite(
            GraphicsContext g, String[] rows, double x, double y, double s, String color) {
        String[] palette = {"#00000000", color, "#ffdab7", "#c088a7", "#2d304a", "#6d719a"};
        for (int r = 0; r < rows.length; r++)
            for (int c = 0; c < rows[r].length(); c++) {
                int v = Character.digit(rows[r].charAt(c), 10);
                if (v > 0) {
                    g.setFill(Color.web(palette[v]));
                    g.fillRect(x + c * s, y + r * s, s, s);
                }
            }
    }

    private static void pac(GraphicsContext g, double x, double y, double size) {
        sprite(
                g,
                new String[] {
                    "000111110000",
                    "001111111100",
                    "011111111110",
                    "111111111100",
                    "111111110000",
                    "111111000000",
                    "111111110000",
                    "111111111100",
                    "011111111110",
                    "001111111100",
                    "000111110000"
                },
                x,
                y,
                size / 12,
                "#d3b670");
    }

    private static void ghost(GraphicsContext g, double x, double y, double s, String color) {
        sprite(
                g,
                new String[] {
                    "000111000",
                    "001111100",
                    "011111110",
                    "111111111",
                    "112211221",
                    "112211221",
                    "114211421",
                    "111111111",
                    "111111111",
                    "110101011"
                },
                x,
                y,
                s,
                color);
        g.setFill(Color.web("#f8f7ff"));
        g.fillRect(x + 2 * s, y + 4 * s, 2 * s, 3 * s);
        g.fillRect(x + 6 * s, y + 4 * s, 2 * s, 3 * s);
        g.setFill(Color.web("#38398e"));
        g.fillRect(x + 3 * s, y + 5 * s, s, 2 * s);
        g.fillRect(x + 7 * s, y + 5 * s, s, 2 * s);
    }

    private static void alien(GraphicsContext g, double x, double y, double s, String color) {
        sprite(
                g,
                new String[] {
                    "00100000100",
                    "00010001000",
                    "00111111100",
                    "01101110110",
                    "11111111111",
                    "10111111101",
                    "10100000101",
                    "00011011000"
                },
                x,
                y,
                s,
                color);
    }

    private static void tet(GraphicsContext g, int x, int y, int s, String color, int[][] cells) {
        for (int[] p : cells) block(g, x + p[0] * (s + 2), y + p[1] * (s + 2), s, s, color);
    }

    private static void card(
            GraphicsContext g, int x, int y, String rank, String suit, String color) {
        g.setFill(Color.web("#f8f1da"));
        g.fillRoundRect(x, y, 92, 130, 7, 7);
        g.setFill(Color.web(color));
        g.setFont(Font.font("Serif", 27));
        g.fillText(rank, x + 10, y + 28);
        g.setFont(Font.font("Serif", 65));
        g.fillText(suit, x + 16, y + 99);
    }

    private static void chip(GraphicsContext g, int x, int y, String color) {
        g.setFill(Color.web(color));
        g.fillOval(x - 30, y - 14, 60, 28);
        g.setStroke(Color.web("#f7f3ea"));
        g.setLineWidth(4);
        g.setLineDashes(8, 7);
        g.strokeOval(x - 25, y - 11, 50, 22);
        g.setLineDashes();
    }

    private void cabinet(GraphicsContext g) {
        stars(g, 470);
        g.setStroke(Color.web("#3b3e58"));
        g.setLineWidth(1);
        for (int x = -400; x < 1000; x += 70) g.strokeLine(240 + (x - 240) * .22, 367, x, 500);
        for (int y = 375; y < 500; y += (y - 341) / 4) g.strokeLine(0, y, 480, y);

        // Layered pixel steps form the case, screen bezel and control deck.
        poly(g, "#373047", new double[] {83, 151, 151, 152, 118, 118, 83},
                new double[] {97, 43, 207, 445, 476, 327, 288});
        poly(g, "#aa9ac4", new double[] {151, 357, 377, 377, 358, 351, 383, 383, 365, 365, 143, 143, 122, 122, 145, 151},
                new double[] {42, 42, 58, 103, 124, 257, 288, 324, 340, 477, 477, 338, 321, 288, 255, 122});
        poly(g, "#282c44", new double[] {155, 355, 371, 371, 352, 345, 377, 377, 359, 359, 149, 149, 128, 128, 151, 157},
                new double[] {48, 48, 61, 100, 121, 259, 290, 320, 337, 471, 471, 335, 318, 291, 258, 122});
        block(g, 157, 55, 202, 48, "#473d54");
        g.setFill(Color.web("#d3b670"));
        g.save();
        g.setFont(PIXEL_FONT);
        g.setTextAlign(TextAlignment.CENTER);
        g.fillText(Ui.BRAND, 258, 85);
        g.restore();
        block(g, 164, 119, 179, 143, "#515a7a");
        g.setFill(Color.web("#141424"));
        g.fillRect(172, 128, 163, 126);
        g.save();
        g.translate(172, 128);
        alien(g, 39, 25, 8, "#86b7b4");
        scanlines(g, 163, 126, .32);
        g.restore();

        poly(g, "#51475e", new double[] {150, 349, 375, 129}, new double[] {263, 263, 290, 290});
        block(g, 130, 292, 245, 23, "#3a3b53");
        block(g, 173, 251, 8, 28, "#aa9ac4");
        block(g, 165, 239, 24, 17, "#c088a7");
        for (int x = 239; x < 326; x += 29) block(g, x, 271, 19, 9, "#d3b670");
        block(g, 199, 360, 112, 76, "#1c1d2e");
        block(g, 239, 374, 32, 11, "#736b87");
        for (int y = 122; y <= 218; y += 19) {
            for (int step = 0; step < 6; step++) {
                g.setFill(Color.web("#584a65"));
                g.fillRect(92 + step * 7, y - step * 6, 7, 4);
            }
        }
    }

    private static void poly(GraphicsContext g, String color, double[] x, double[] y) {
        g.setFill(Color.web(color));
        g.fillPolygon(x, y, x.length);
    }
}
