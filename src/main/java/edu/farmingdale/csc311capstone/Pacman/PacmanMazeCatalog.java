package edu.farmingdale.csc311capstone.Pacman;

import edu.farmingdale.csc311capstone.Pacman.PacmanMechanics.Cell;

import java.util.List;
import java.util.Set;

/** Handcrafted boards in play order. Level numbers continue when the catalog loops. */
final class PacmanMazeCatalog {
    private static final List<PacmanMaze> MAZES = List.of(
            new PacmanMaze("neon-junction", "Neon Junction", """
                    #################
                    #P...o..........#
                    #.###.###.###.#.#
                    #..............o#
                    ###.###.#.###.###
                    #.....#123#.....#
                    #.###.#.#.#.###.#
                    ......#.4.#......
                    ###.###.#.###.###
                    #.......F.......#
                    #.###.###.###.#.#
                    #o.............o#
                    #################
                    """, List.of(
                    new Cell(1, 15), new Cell(1, 1), new Cell(11, 15), new Cell(11, 1)),
                    Set.of(7)),
            new PacmanMaze("twin-loops", "Twin Loops", """
                    #################
                    #.P..o..........#
                    #.#####...#####.#
                    #.#...#.#.#...#.#
                    #.#.#...#...#.#o#
                    #...#..123..#...#
                    ....###...###....
                    #.#....4#.....#.#
                    #.###.#####.###.#
                    #.....#.F.#.....#
                    #.###o..#...###.#
                    #.............o.#
                    #################
                    """, List.of(
                    new Cell(1, 14), new Cell(3, 1), new Cell(11, 15), new Cell(11, 1)),
                    Set.of(6)),
            new PacmanMaze("crosswind", "Crosswind", """
                    #################
                    #..............o#
                    #.####.#.######.#
                    .o.....#.........
                    ###.##..1##.###.#
                    #...#..#23..#...#
                    #.#.#.###.#.#.#.#
                    #.....#.F4#.....#
                    #.###...##.#.####
                    .........#....o..
                    #.######.#.####.#
                    #.P...o.........#
                    #################
                    """, List.of(
                    new Cell(1, 15), new Cell(1, 1), new Cell(11, 15), new Cell(11, 1)),
                    Set.of(3, 9)),
            new PacmanMaze("switchback", "Switchback", """
                    #################
                    #...............#
                    #.#######.#####.#
                    #...o.#...#.....#
                    ###.#.#.###.###.#
                    ....#.123......o.
                    #.####.####.#.#.#
                    #......#.4..#...#
                    #.####.#.#####..#
                    #.#o...#.F...#..#
                    #.#.#####.##.#..#
                    #..........o..P.#
                    #################
                    """, List.of(
                    new Cell(1, 15), new Cell(1, 2), new Cell(9, 15), new Cell(11, 1)),
                    Set.of(5)),
            new PacmanMaze("split-circuit", "Split Circuit", """
                    #################
                    #......#o...P...#
                    #.####.#.######.#
                    #o#....#...#....#
                    ..#.#####..#.##..
                    #...#...#F...#..#
                    ###.#.#.####.#.##
                    #.....#.123..#..#
                    ..####.#####4##o.
                    #....#.....#....#
                    #.##.#.###.#.##.#
                    #.o.............#
                    #################
                    """, List.of(
                    new Cell(1, 15), new Cell(1, 1), new Cell(11, 14), new Cell(9, 1)),
                    Set.of(4, 8)),
            new PacmanMaze("pinwheel", "Pinwheel", """
                    #################
                    #..o............#
                    #.#########.#.#.#
                    #...#.123...#.#o#
                    ###.#.#####.#.#.#
                    #...#.#.4.#...#.#
                    #.#...#.#.#####.#
                    ..###.F.#........
                    #...###.#######.#
                    ###.....#....o#.#
                    #.#####.#.###.#.#
                    #..P...o........#
                    #################
                    """, List.of(
                    new Cell(1, 15), new Cell(1, 1), new Cell(11, 15), new Cell(9, 3)),
                    Set.of(7)),
            new PacmanMaze("gridlock", "Gridlock", """
                    #################
                    #..P.....o......#
                    #.#.###.#.#.###.#
                    #o#...#.#.#.....#
                    #.###.#.#.###.###
                    #.....#F21#...o.#
                    ..#####.#######..
                    #.#.....#3....#.#
                    #.#.###.#.#####.#
                    #.#.#...#4#.....#
                    #.#.#.###.#.###.#
                    #...o...........#
                    #################
                    """, List.of(
                    new Cell(1, 15), new Cell(3, 1), new Cell(11, 15), new Cell(11, 2)),
                    Set.of(6)),
            new PacmanMaze("the-gauntlet", "The Gauntlet", """
                    #################
                    #o..............#
                    #.###.#.#######.#
                    #.#...#.#...o.#.#
                    #.#.###.#.###.#.#
                    #.#..123#.#...#.#
                    #.#.#####.#.###.#
                    #.#.#..4..#.....#
                    #.#.#.#########.#
                    ..o.#..F.........
                    #.###########.#.#
                    #.........P...o.#
                    #################
                    """, List.of(
                    new Cell(1, 14), new Cell(1, 1), new Cell(11, 15), new Cell(11, 1)),
                    Set.of(9)));

    private PacmanMazeCatalog() {}

    static PacmanMaze forLevel(int level) {
        return MAZES.get(Math.floorMod(level - 1, MAZES.size()));
    }

    static List<PacmanMaze> mazes() {
        return MAZES;
    }
}
