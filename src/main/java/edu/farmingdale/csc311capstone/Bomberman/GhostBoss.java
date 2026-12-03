package edu.farmingdale.csc311capstone.Bomberman;
import java.util.List;
public final class GhostBoss extends Boss {
    public static final int TILE_SIZE=4;
    public GhostBoss(){super("Phantom King",BombermanBalance.BOSS_HP[2],TILE_SIZE);}
    protected int world(){return 2;}
    protected List<Attack> available(){return switch(phase()){
        case 1->List.of(Attack.TELEPORT,Attack.CROSS,Attack.BARRAGE);
        case 2->List.of(Attack.TELEPORT,Attack.LASERS,Attack.REDIRECT,Attack.REMOTE,Attack.SKULLS);
        case 3->List.of(Attack.TELEPORT,Attack.LASERS,Attack.REDIRECT,Attack.REMOTE,Attack.SUMMON,Attack.SKULLS);
        default->List.of(Attack.ULTIMATE,Attack.TELEPORT,Attack.LASERS,Attack.REMOTE,Attack.REDIRECT);};}
}
