package edu.farmingdale.csc311capstone.Bomberman;

/** Stage data only: encounter creation and progression stay in the campaign. */
record StageConfiguration(int stage, int world, int arenaStage, boolean bossStage,
                          int enemyCount, int timeLimit, int startingRange,
                          int startingCapacity, int startingSpeed) {
    enum Mode { STORY, TIME_ATTACK, BOSS_RUSH }
    static final int ROWS = 17, COLUMNS = 25, TILE = 32;

    static StageConfiguration forStage(Mode mode, int stage) {
        int world = mode == Mode.STORY ? (stage - 1) / 4 : stage - 1;
        return new StageConfiguration(stage, world, mode == Mode.TIME_ATTACK ? stage * 3 : stage,
                mode == Mode.BOSS_RUSH || (mode == Mode.STORY && stage % 4 == 0),
                2 + world * 2 + (stage - 1) % 4, 180 - (stage - 1) * 20,
                mode == Mode.BOSS_RUSH ? 4 : 2, mode == Mode.BOSS_RUSH ? 3 : 1,
                mode == Mode.BOSS_RUSH ? 1 : 0);
    }
    static long arenaSeed(int arenaStage) { return 311L + arenaStage * 97L; }
    static double crateChance(int arenaStage) { return 0.18 + arenaStage * 0.006; }
    static int totalStages(Mode mode) { return mode == Mode.STORY ? 12 : 3; }
}
