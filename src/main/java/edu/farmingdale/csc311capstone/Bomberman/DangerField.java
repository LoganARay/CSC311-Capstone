package edu.farmingdale.csc311capstone.Bomberman;

import java.util.*;

/** Cached time-to-impact field with chronological terrain updates and recursive chains. */
public final class DangerField {
    private final CampaignGame game;
    private final double builtAt;
    private final double[][] impact=new double[ArenaMap.ROWS][ArenaMap.COLUMNS];
    private final double[][] until=new double[ArenaMap.ROWS][ArenaMap.COLUMNS];
    public DangerField(CampaignGame game) {
        this.game=game;builtAt=game.elapsed();
        for(var row:impact) Arrays.fill(row,Double.POSITIVE_INFINITY);
        var times=new IdentityHashMap<Bomb,Double>();
        for(Bomb b:game.getBombs()) times.put(b,game.remote(b)?.8:b.getSecondsRemaining());
        var forecasts=new IdentityHashMap<Bomb,List<Boss.Cell>>();
        int[][] terrain=Arrays.stream(game.arena().tiles()).map(int[]::clone).toArray(int[][]::new);
        var ordered=new ArrayList<>(game.getBombs());ordered.sort(Comparator.comparingDouble(times::get));
        var processed=Collections.newSetFromMap(new IdentityHashMap<Bomb,Boolean>());
        for(Bomb b:ordered)trace(game,b,times.get(b),terrain,times,processed,forecasts);
        for(Bomb b:game.getBombs()) {
            for(var cell:forecasts.get(b)) mark(cell,times.get(b),game.remote(b)?Double.POSITIVE_INFINITY:times.get(b)+BombermanBalance.FLAME);
            var motion=game.motion(b);
            if(motion!=null&&(motion.dr!=0||motion.dc!=0)) {
                int r=b.getRow(),c=b.getColumn();
                for(int n=0;n<4;n++){r+=motion.dr;c+=motion.dc;if(!game.arena().open(r,c))break;for(var cell:game.rays(r,c,motion.range))mark(cell,Math.min(times.get(b),.8),game.remote(b)?Double.POSITIVE_INFINITY:times.get(b)+.4);}
            }
        }
        for(var b:game.blasts()) mark(new Boss.Cell(b.row(),b.column()),0,b.expires()-game.elapsed());
        for(var h:game.hazards()) mark(h.cell(),Math.max(0,h.at()-game.elapsed()),h.at()-game.elapsed()+h.duration());
        Boss boss=game.boss();
        if(boss!=null&&boss.state()==Boss.State.TELEGRAPHING) for(var c:boss.warning())mark(c,boss.clockRemaining(),boss.clockRemaining()+.6);
    }
    private static void trace(CampaignGame game,Bomb bomb,double time,int[][] terrain,Map<Bomb,Double> times,Set<Bomb> processed,Map<Bomb,List<Boss.Cell>> forecasts){
        if(!processed.add(bomb))return;
        times.put(bomb,time);var cells=new ArrayList<Boss.Cell>();cells.add(new Boss.Cell(bomb.getRow(),bomb.getColumn()));
        for(int[] d:GridNavigator.DIRECTIONS)for(int distance=1;distance<=game.motion(bomb).range;distance++){
            int r=bomb.getRow()+d[0]*distance,c=bomb.getColumn()+d[1]*distance;
            if(!game.arena().inside(r,c)||terrain[r][c]==GameMap.WALL)break;
            cells.add(new Boss.Cell(r,c));if(terrain[r][c]==GameMap.BLOCK){terrain[r][c]=GameMap.EMPTY;break;}
        }
        forecasts.put(bomb,cells);
        for(Bomb other:game.getBombs())if(!processed.contains(other)&&cells.contains(new Boss.Cell(other.getRow(),other.getColumn())))trace(game,other,Math.min(time,times.get(other)),terrain,times,processed,forecasts);
    }
    private void mark(Boss.Cell c,double time,double end) {
        if(c.row()<0||c.column()<0||c.row()>=ArenaMap.ROWS||c.column()>=ArenaMap.COLUMNS)return;
        impact[c.row()][c.column()]=Math.min(impact[c.row()][c.column()],time);
        until[c.row()][c.column()]=Math.max(until[c.row()][c.column()],end);
    }
    public double impact(int r,int c){return Math.max(0,impact[r][c]-(game.elapsed()-builtAt));}
    public boolean safe(int r,int c,double arrival,double horizon) {
        arrival+=game.elapsed()-builtAt;
        return arrival>until[r][c]+.08||impact[r][c]>arrival+horizon;
    }
    public boolean footprintSafe(int r,int c,int size,double horizon) {
        for(int y=r;y<r+size;y++)for(int x=c;x<c+size;x++)if(!safe(y,x,0,horizon))return false;
        return true;
    }
}
