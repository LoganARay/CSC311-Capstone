package edu.farmingdale.csc311capstone.Bomberman;

import java.util.*;

public final class ArenaMap extends GameMap {
    public static final int ROWS=13, COLUMNS=15, TILE=32, WIDTH=COLUMNS*TILE, HEIGHT=ROWS*TILE;
    private final int[][] tiles=new int[ROWS][COLUMNS];
    public ArenaMap(int stage,boolean boss) { this(stage,boss,Math.min(2,Math.max(0,(stage-1)/4))); }
    public ArenaMap(int stage,boolean boss,int world) {
        Random random=new Random(311L+stage*97L);
        for(int r=0;r<ROWS;r++) for(int c=0;c<COLUMNS;c++) {
            boolean boundary=r==0||c==0||r==ROWS-1||c==COLUMNS-1;
            boolean pillar=r%2==0&&c%2==0;
            tiles[r][c]=boundary||pillar?WALL:random.nextDouble()<(.40+world*.045)?BLOCK:EMPTY;
        }
        if(boss) {
            // Clear only crossing footprint-width lanes; retain the remaining classic pillars.
            int size=world==2?GhostBoss.TILE_SIZE:CrabBoss.TILE_SIZE;
            int laneRow=(ROWS-size)/2,laneColumn=(COLUMNS-size)/2;
            if(size%2==1&&laneColumn%2==0)laneColumn--;
            for(int r=3;r<ROWS-3;r++)for(int c=3;c<COLUMNS-3;c++)
                if((r>=laneRow&&r<laneRow+size)||(c>=laneColumn&&c<laneColumn+size))tiles[r][c]=EMPTY;
            for(int[] cell:new int[][]{{2,3},{3,3},{3,4}})if(tiles[cell[0]][cell[1]]!=WALL)tiles[cell[0]][cell[1]]=EMPTY;
            for(int c:new int[]{1,COLUMNS-2}) for(int r:new int[]{3,5,ROWS-4}) tiles[r][c]=BLOCK;
        }
        for(int c=1;c<COLUMNS-1;c++) tiles[1][c]=tiles[ROWS-2][c]=EMPTY;
        for(int r=1;r<ROWS-1;r++) tiles[r][1]=tiles[r][COLUMNS-2]=EMPTY;
        tiles[1][2]=tiles[1][3]=tiles[2][1]=tiles[3][1]=EMPTY;
        if(boss) { tiles[3][1]=BLOCK; tiles[ROWS-4][COLUMNS-2]=BLOCK; }
        tiles[1][1]=EMPTY;
    }
    public static Boss.Cell exit() { return new Boss.Cell(ROWS-2,COLUMNS-2); }
    @Override public int[][] getGrid(){return tiles;}
    @Override public boolean isInside(int r,int c){return inside(r,c);}
    @Override public int countBlocks(){return (int)Arrays.stream(tiles).flatMapToInt(Arrays::stream).filter(v->v==BLOCK).count();}
    public int[][] tiles(){return tiles;}
    public boolean inside(int r,int c){return r>=0&&c>=0&&r<ROWS&&c<COLUMNS;}
    public boolean open(int r,int c){return inside(r,c)&&tiles[r][c]==EMPTY;}
}
