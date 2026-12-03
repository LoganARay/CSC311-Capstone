package edu.farmingdale.csc311capstone.Bomberman;

import java.util.*;

public final class ArenaEnemy {
    public enum Type { BALLOON, BEETLE, FIRE_GHOST }
    public final Type type;
    public int row,column;
    public double drawRow,drawColumn;
    public final boolean summoned;
    private int direction,steps;
    private double cooldown;
    public ArenaEnemy(Type t,int r,int c){this(t,r,c,false);}
    public ArenaEnemy(Type t,int r,int c,boolean summon){type=t;row=r;column=c;drawRow=r;drawColumn=c;summoned=summon;cooldown=interval();}
    double interval(){return BombermanBalance.ENEMY_INTERVALS[type.ordinal()];}
    void update(double dt,CampaignGame game) {
        double a=Math.min(1,dt*16);drawRow+=(row-drawRow)*a;drawColumn+=(column-drawColumn)*a;
        cooldown-=dt;if(cooldown>0)return;cooldown+=interval();steps++;
        var from=new Boss.Cell(row,column);var target=type==Type.FIRE_GHOST?game.predictedPlayer(.35):game.playerCell();
        if(type!=Type.BALLOON) {
            var path=GridNavigator.path(from,c->c.equals(target),c->game.enemyWalkable(c.row(),c.column(),this)
                &&game.danger().safe(c.row(),c.column(),0,type==Type.FIRE_GHOST?.8:.45));
            if(path.size()>1){row=path.get(1).row();column=path.get(1).column();return;}
        } else if(steps%5==0)direction=game.random().nextInt(4);
        for(int n=0;n<4;n++) {
            int[] d=GridNavigator.DIRECTIONS[(direction+n)%4];int r=row+d[0],c=column+d[1];
            if(game.enemyWalkable(r,c,this)&&(type==Type.BALLOON&&steps%3!=0||game.danger().safe(r,c,0,.4))) {
                row=r;column=c;direction=(direction+n)%4;return;
            }
        }
    }
}
