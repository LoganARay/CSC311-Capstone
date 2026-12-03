package edu.farmingdale.csc311capstone.Bomberman;

public final class BombermanBalance {
    private BombermanBalance() {}
    public static final int LIVES=3, MAX_BOMBS=4, MAX_RANGE=4, MAX_SPEED=5, MAX_HAZARDS=44, MAX_HOSTILE_BOMBS=6;
    public static final double FUSE=2, FLAME=.4, RESPAWN_IMMUNITY=2, AI_INTERVAL=.18, KICK_INTERVAL=.12, THROW_DURATION=.65;
    public static final double SKULL_DURATION=12, DROP_EARLY=.45, DROP_MIDDLE=.48, DROP_LATE=.5;
    public static final int[] SUPPLY_BOMBS={4,7,10}, SUPPLY_FIRE={4,7,10}, SUPPLY_SPEED={2,4,5};
    public static final double[] PLAYER_INTERVALS={.19,.177,.164,.151,.138,.125};
    public static final int[][] STORY_ENEMIES={{2,3,4},{3,4,5},{4,5,6}};
    public static final int[] TIME_ATTACK_ENEMIES={3,4,5};
    public static final double[] ENEMY_INTERVALS={.76,.58,.46};
    public static final int[] BOSS_HP={8,10,14};
    public static final double[] BOSS_MOVE={.39,.32,.29};
    public static final int RUSH_CAPACITY=3, RUSH_RANGE=4, RUSH_SPEED=2;
    public static final int[] BOSS_SUPPLY_BOMBS={5,7,10}, BOSS_SUPPLY_FIRE={6,8,10}, BOSS_SUPPLY_SPEED={3,4,5};
    public static final double[] BOSS_EVASION={.65,.80,.90};
    public static final double EXTRA_WARNING=.25, POST_EXPOSURE_GRACE=.3, DEFEAT_FADE=.75;
    // Tile contact masks match the cleaned artwork; explosion targets retain the full footprint.
    public static final int[][] CONTACT_ROWS={{3,7,7},{2,7,2},{15,15,15,15}};
    public static final double BOSS_HURT=.35, BOSS_HIT_COOLDOWN=2, PHASE_TRANSITION=.8, SIMULATION_STEP=.025;
    public static final double[][] PHASE_THRESHOLDS={{.5},{.7,.35},{.7,.4,.15}};
    public static final double[][] VULNERABILITY={{3.1,2.9},{3,2.85,2.7},{2.95,2.85,2.75,2.6}};
    public static final double PHASE_MOVE_GAIN=.035, MIN_BOSS_INTERVAL=.19, BOSS_FIRST_MOVE=1.3;
    public static final double MIN_COOLDOWN=.65, PHASE_COOLDOWN_GAIN=.12, BOSS_REACTION=.22, CHARGE_STEP=1.0/9;
    public static final double SLOW_INTERVAL=.3, HASTE_INTERVAL=.095, HOSTILE_REMOTE_TIMEOUT=6;
    public static final int MAX_SUMMONS=3, SUMMON_BUDGET=6, SKULL_POINTS=6000;
    public static int weight(CampaignGame.Upgrade u){return switch(u){
        case EXTRA_BOMB->32;case EXPLOSION_EXPANDER->34;case MAXIMUM_EXPLOSION->5;case ACCELERATOR->20;
        case REMOTE_CONTROL->12;case KICK->14;case SKULL->4;};}
    public record Timing(double warning,double execution,double recovery,double cooldown,double projectileSpeed) {}
    public static Timing timing(Boss.Attack a) {
        Timing base=switch(a) {
            case SLAM -> new Timing(1.15,.35,.5,1.35,0);
            case DOUBLE_SLAM -> new Timing(1.05,1.2,.6,1.1,0);
            case SHOCKWAVE -> new Timing(1.1,1.1,.45,1.3,5);
            case DEBRIS -> new Timing(1.2,.75,.5,1.2,0);
            case CLAW -> new Timing(1.25,.7,.6,1.35,0);
            case CHARGE -> new Timing(1.2,.7,.65,1.5,9);
            case BARRAGE -> new Timing(1.1,.45,.55,1.4,0);
            case CROSS -> new Timing(1.1,.4,.5,1.3,0);
            case SPARKS -> new Timing(.9,1,.4,1.1,5);
            case PROJECTILES -> new Timing(1.05,1.15,.45,1.25,5);
            case DIVE -> new Timing(1.3,.45,.65,1.4,0);
            case CHAIN -> new Timing(1.2,.8,.5,1.25,0);
            case TELEPORT -> new Timing(1.3,.3,.5,1.3,0);
            case LASERS -> new Timing(1.25,1.2,.5,1.2,0);
            case REDIRECT -> new Timing(1.2,.65,.5,1.2,0);
            case REMOTE -> new Timing(1.3,.6,.5,1.3,0);
            case SKULLS -> new Timing(1.1,.35,.45,1.15,0);
            case SUMMON -> new Timing(1.2,.4,.5,1.25,0);
            case ULTIMATE -> new Timing(1.5,1.8,.65,1.2,4);
        };
        return new Timing(base.warning()+EXTRA_WARNING,base.execution(),base.recovery(),base.cooldown(),base.projectileSpeed());
    }
}
