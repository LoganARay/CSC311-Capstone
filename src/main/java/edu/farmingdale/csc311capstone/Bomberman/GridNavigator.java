package edu.farmingdale.csc311capstone.Bomberman;

import java.util.*;
import java.util.function.Predicate;

public final class GridNavigator {
    public static final int[][] DIRECTIONS={{-1,0},{0,1},{1,0},{0,-1}};
    private GridNavigator() {}
    public static List<Boss.Cell> path(Boss.Cell start,Predicate<Boss.Cell> goal,Predicate<Boss.Cell> allowed) {
        var queue=new ArrayDeque<Boss.Cell>();
        var previous=new HashMap<Boss.Cell,Boss.Cell>();
        queue.add(start);previous.put(start,null);
        while(!queue.isEmpty()) {
            var cell=queue.remove();
            if(goal.test(cell)) {
                var result=new ArrayList<Boss.Cell>();
                while(cell!=null){result.add(cell);cell=previous.get(cell);}
                Collections.reverse(result);return result;
            }
            for(int[] d:DIRECTIONS) {
                var next=new Boss.Cell(cell.row()+d[0],cell.column()+d[1]);
                if(next.row()>0&&next.column()>0&&next.row()<ArenaMap.ROWS-1&&next.column()<ArenaMap.COLUMNS-1
                        &&!previous.containsKey(next)&&allowed.test(next)) {previous.put(next,cell);queue.add(next);}
            }
        }
        return List.of();
    }
    public static int distance(Boss.Cell a,Boss.Cell b){return Math.abs(a.row()-b.row())+Math.abs(a.column()-b.column());}
}
