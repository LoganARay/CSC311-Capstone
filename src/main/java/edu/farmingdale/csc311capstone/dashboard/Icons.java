package edu.farmingdale.csc311capstone.dashboard;

import javafx.scene.Group;
import javafx.scene.shape.SVGPath;

/** Original pixel masks for the arcade shell and its controls. */
public final class Icons {
    private Icons() {}

    public static Group of(String name) {
        String mask = switch (name) {
            case "home" -> "...#.../..###../.#####./#######/.##.##./.##.##./.##.##.";
            case "trophy" -> ".#####./#######/#.###.#/.#####./..###../...#.../.#####.";
            case "stats" -> ".....##/.....##/..##.##/..##.##/#.##.##/#.##.##/#.##.##";
            case "profile" -> "..###../..###../..###../......./.#####./#######/#######";
            case "settings" -> "..###../.#.#.#./##...##/.#...#./##...##/.#.#.#./..###..";
            case "clock" -> "..###../.#...#./#..#..#/#..##.#/#.....#/.#...#./..###..";
            case "star" -> "...#.../...#.../.#####./#######/.#####./..#.#../.#...#.";
            case "search" -> ".###.../#...#../#...#../#...#../.###.#./.....#./......#";
            case "lock" -> "..###../.#...#./.#...#./#######/###.###/###.###/#######";
            case "mascot" -> ".#.....#./..#...#../.#######./###.#.###/#########/#.#####.#/#.#...#.#/...#.#...";
            default -> "..#####../.#######./###.#####/##...#.##/###.#####/###...###/.#.....#.";
        };
        return pixels(mask, 2);
    }

    public static Group player(boolean guest, int scale) {
        Group avatar = pixels(
                "...#####.../..#######../.#########./.#########./##.......##/##.#...#.##/"
                        + ".#.......#./..##...##../...#####.../..#######../.#########.",
                scale);
        avatar.getStyleClass().add(guest ? "guest-pixels" : "player-pixels");
        return avatar;
    }

    private static Group pixels(String mask, int scale) {
        SVGPath art = new SVGPath();
        StringBuilder path = new StringBuilder();
        String[] rows = mask.split("/");
        for (int y = 0; y < rows.length; y++) {
            for (int x = 0; x < rows[y].length(); x++) {
                if (rows[y].charAt(x) == '#') {
                    path.append("M").append(x * scale).append(" ").append(y * scale)
                            .append("h").append(scale).append("v").append(scale)
                            .append("h-").append(scale).append("z ");
                }
            }
        }
        art.setContent(path.toString());
        art.getStyleClass().add("pixel-icon");
        Group group = new Group(art);
        group.setMouseTransparent(true);
        return group;
    }
}
