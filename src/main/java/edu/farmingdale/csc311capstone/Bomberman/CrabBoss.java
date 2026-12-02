package edu.farmingdale.csc311capstone.Bomberman;
import java.util.List;
public final class CrabBoss extends Boss {
    public static final int TILE_SIZE=3;
    public CrabBoss(){super("Dreadclaw",BombermanBalance.BOSS_HP[0],TILE_SIZE);}
    protected int world(){return 0;}
    protected List<Attack> available(){return phase()==1?List.of(Attack.SLAM,Attack.CHARGE,Attack.SHOCKWAVE,Attack.CLAW)
        :List.of(Attack.DOUBLE_SLAM,Attack.CHARGE,Attack.SHOCKWAVE,Attack.DEBRIS,Attack.CLAW);}
}
