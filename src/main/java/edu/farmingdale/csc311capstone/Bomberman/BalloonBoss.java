package edu.farmingdale.csc311capstone.Bomberman;
import java.util.List;
public final class BalloonBoss extends Boss {
    public static final int TILE_SIZE=3;
    public BalloonBoss(){super("Doom Balloon",BombermanBalance.BOSS_HP[1],TILE_SIZE);}
    protected int world(){return 1;}
    protected List<Attack> available(){return phase()==1?List.of(Attack.CROSS,Attack.BARRAGE)
        :phase()==2?List.of(Attack.CROSS,Attack.BARRAGE,Attack.PROJECTILES,Attack.DIVE,Attack.SPARKS)
        :List.of(Attack.CROSS,Attack.BARRAGE,Attack.PROJECTILES,Attack.DIVE,Attack.CHAIN);}
}
