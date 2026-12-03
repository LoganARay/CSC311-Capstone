package edu.farmingdale.csc311capstone.Bomberman;

import java.util.ArrayList;
import java.util.List;

public class BombermanGame {
    private static final int ENEMY_COLUMN = 9;
    private static final int PATROL_START_ROW = 1;
    private static final int PATROL_END_ROW = 4;
    public static final int LEVEL_COUNT = 3;
    static final double BLAST_DURATION = 0.4;

    enum Pickup { RANGE, SHIELD }

    private int level;
    private int range;
    private boolean shield;
    private boolean recovering;
    private boolean levelCleared;
    private final Pickup[][] pickups = new Pickup[9][11];

    private int enemyRow;
    private int enemyDirection;
    private double enemyStepRemaining;
    private boolean enemyAlive;
    private double enemyFallRemaining;
    private boolean running;
    private boolean paused;
    private boolean gameOver;
    private boolean won;
    private int score;
    // Each entry stores an explosion square as {row, column}.
    private final List<int[]> explosionCells = new ArrayList<>();
    private double explosionSecondsRemaining;
    private Player player;
    private GameMap map;
    private final List<Bomb> bombs = new ArrayList<>();

    public BombermanGame() {
        initializeGame();
    }

    public void initializeGame() {
        level = 1;
        score = 0;
        range = 2;
        shield = false;
        prepareLevel();
    }

    private void prepareLevel() {
        player = new Player(1, 1);
        enemyRow = PATROL_END_ROW;
        enemyDirection = -1;
        enemyStepRemaining = patrolInterval();
        enemyAlive = true;
        enemyFallRemaining = 0;
        map = new GameMap(level);
        for (Pickup[] row : pickups) java.util.Arrays.fill(row, null);
        levelCleared = false;
        recovering = false;
        bombs.clear();
        running = false;
        paused = false;
        gameOver = false;
        won = false;
        explosionCells.clear();
        explosionSecondsRemaining = 0;
    }

    public void startGame() {
        if (levelCleared) {
            level++;
            prepareLevel();
        }
        if (!gameOver && !won) {
            running = true;
            paused = false;
        }
    }

    public void pauseGame() {
        if (running) {
            running = false;
            paused = true;
        }
    }

    public boolean isPaused() {
        return paused;
    }

    public void movePlayer(int rowChange, int columnChange) {
        if (!running || Math.abs((long) rowChange) + Math.abs((long) columnChange) != 1) {
            return;
        }

        int row = player.getRow() + rowChange;
        int column = player.getColumn() + columnChange;
        if (!map.isInside(row, column)
                || map.getGrid()[row][column] != GameMap.EMPTY) {
            return;
        }

        // The player can leave a newly placed bomb, but cannot walk back onto it.
        if (hasBombAt(row, column)) {
            return;
        }

        player.setRow(row);
        player.setColumn(column);
        checkPlayerHit();
        if (running && !isInExplosion(row, column)) {
            Pickup pickup = pickups[row][column];
            pickups[row][column] = null;
            if (pickup == Pickup.RANGE) range = 3;
            if (pickup == Pickup.SHIELD) shield = true;
        }
    }

    public boolean isRunning() {
        return running;
    }

    public void updateGame(double elapsedSeconds) {
        if (!running || !Double.isFinite(elapsedSeconds) || elapsedSeconds <= 0) {
            return;
        }

        elapsedSeconds = Math.min(elapsedSeconds, 5);
        while (running && elapsedSeconds > 0) {
            boolean blasting = !explosionCells.isEmpty();
            Bomb bomb = bombs.isEmpty() ? null : bombs.getFirst();
            double step = elapsedSeconds;
            if (enemyAlive) step = Math.min(step, enemyStepRemaining);
            if (blasting) step = Math.min(step, explosionSecondsRemaining);
            if (bomb != null) step = Math.min(step, bomb.getSecondsRemaining());
            elapsedSeconds -= step;
            enemyFallRemaining = Math.max(0, enemyFallRemaining - step);

            if (blasting) {
                explosionSecondsRemaining -= step;
                if (explosionSecondsRemaining <= 1e-9) {
                    explosionCells.clear();
                    recovering = false;
                    if (map.countBlocks() == 0) {
                        won = level == LEVEL_COUNT;
                        levelCleared = !won;
                        running = false;
                    }
                }
            } else if (bomb != null) {
                bomb.update(step);
                if (bomb.getSecondsRemaining() <= 1e-9) {
                    bombs.clear();
                    explodeBomb(bomb);
                }
            }
            if (running && enemyAlive) updateEnemy(step);
        }
    }

    private double patrolInterval() {
        return switch (level) {
            case 2 -> 0.42;
            case 3 -> 0.34;
            default -> 0.5;
        };
    }

    private void updateEnemy(double elapsedSeconds) {
        enemyStepRemaining -= elapsedSeconds;
        while (enemyStepRemaining <= 1e-9 && enemyAlive && running) {
            enemyStepRemaining += patrolInterval();
            int nextRow = enemyRow + enemyDirection;
            if (!canPatrolTo(nextRow)) {
                enemyDirection = -enemyDirection;
                nextRow = enemyRow + enemyDirection;
            }
            if (canPatrolTo(nextRow)) {
                enemyRow = nextRow;
                checkEnemyHit();
                checkPlayerHit();
            }
        }
    }

    private boolean canPatrolTo(int row) {
        return row >= PATROL_START_ROW && row <= PATROL_END_ROW
                && map.getGrid()[row][ENEMY_COLUMN] == GameMap.EMPTY
                && !hasBombAt(row, ENEMY_COLUMN);
    }

    private boolean hasBombAt(int row, int column) {
        for (Bomb bomb : bombs) {
            if (bomb.getRow() == row && bomb.getColumn() == column) {
                return true;
            }
        }
        return false;
    }

    public int getEnemyRow() {
        return enemyRow;
    }

    public int getEnemyColumn() {
        return ENEMY_COLUMN;
    }

    public boolean isEnemyAlive() {
        return enemyAlive;
    }

    public void placeBomb() {
        if (running && bombs.isEmpty() && explosionCells.isEmpty()) {
            bombs.add(new Bomb(player.getRow(), player.getColumn()));
        }
    }

    private void explodeBomb(Bomb bomb) {
        explosionCells.clear();
        explosionCells.add(new int[]{bomb.getRow(), bomb.getColumn()});
        int[][] directions = {{-1, 0}, {1, 0}, {0, -1}, {0, 1}};

        for (int[] direction : directions) {
            for (int distance = 1; distance <= range; distance++) {
                int row = bomb.getRow() + direction[0] * distance;
                int column = bomb.getColumn() + direction[1] * distance;
                if (!map.isInside(row, column)
                        || map.getGrid()[row][column] == GameMap.WALL) {
                    break;
                }

                explosionCells.add(new int[]{row, column});
                if (map.getGrid()[row][column] == GameMap.BLOCK) {
                    map.getGrid()[row][column] = GameMap.EMPTY;
                    score += 50;
                    if ((row + column + level) % 4 == 0) {
                        pickups[row][column] = range == 2 ? Pickup.RANGE : Pickup.SHIELD;
                    }
                    break;
                }
            }
        }

        explosionSecondsRemaining = BLAST_DURATION;
        checkEnemyHit();
        checkPlayerHit();
    }

    private void checkEnemyHit() {
        if (enemyAlive && isInExplosion(enemyRow, ENEMY_COLUMN)) {
            enemyAlive = false;
            enemyFallRemaining = BLAST_DURATION;
            score += 100;
        }
    }

    private void checkPlayerHit() {
        int row = player.getRow();
        int column = player.getColumn();
        if ((!recovering && isInExplosion(row, column))
                || (enemyAlive && row == enemyRow && column == ENEMY_COLUMN)) {
            if (shield) {
                shield = false;
                recovering = !explosionCells.isEmpty();
                player.setRow(1);
                player.setColumn(1);
            } else {
                gameOver = true;
                running = false;
            }
        }
    }

    private boolean isInExplosion(int row, int column) {
        for (int[] cell : explosionCells) {
            if (row == cell[0] && column == cell[1]) {
                return true;
            }
        }
        return false;
    }

    public int getLevel() { return level; }
    public boolean isLevelCleared() { return levelCleared; }
    public int getRange() { return range; }
    public boolean hasShield() { return shield; }
    public double getBlastRemaining() { return explosionSecondsRemaining; }
    public double getEnemyFallRemaining() { return enemyFallRemaining; }
    public int getEnemyDirection() { return enemyDirection; }
    Pickup pickupAt(int row, int column) { return pickups[row][column]; }

    public boolean isGameOver() {
        return gameOver;
    }

    public int getScore() {
        return score;
    }

    public boolean hasWon() {
        return won;
    }

    public List<int[]> getExplosionCells() {
        return explosionCells;
    }

    public void resetGame() {
        initializeGame();
    }

    public Player getPlayer() {
        return player;
    }

    public GameMap getMap() {
        return map;
    }

    public List<Bomb> getBombs() {
        return bombs;
    }
}
