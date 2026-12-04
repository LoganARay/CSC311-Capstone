package edu.farmingdale.csc311capstone.Bomberman;

import java.util.*;

public abstract class Boss {
    public enum State { MOVING, TELEGRAPHING, ATTACKING, RECOVERY, VULNERABLE, HURT, PHASE_TRANSITION, TRANSFORMING, DISENGAGING, DEFEATED }
    public enum Attack { SLAM, SHOCKWAVE, DEBRIS, CLAW, CHARGE, DOUBLE_SLAM, BARRAGE, CROSS, SPARKS, PROJECTILES, DIVE, CHAIN, TELEPORT, LASERS, REDIRECT, REMOTE, SKULLS, SUMMON, ULTIMATE }
    public record Cell(int row,int column) {}
    public final String name;public final int maximumHealth,size;
    protected int row,column;protected State state=State.MOVING;
    private int health,phase=1,chargeRow,chargeColumn;
    private double defeatRemaining,damageCooldown,openingRemaining;
    private int blockedMoves;
    private Cell previousAnchor;
    private double clock=BombermanBalance.BOSS_FIRST_MOVE,movementClock,drawRow,drawColumn;
    private Attack attack=Attack.SLAM,previous;
    private Cell destination;
    private final List<Cell> warning=new ArrayList<>();
    private final Set<Long> spentExplosions=new HashSet<>();
    protected Boss(String name,int hp,int size){this.name=name;maximumHealth=health=hp;this.size=size;row=(ArenaMap.ROWS-size)/2;column=(ArenaMap.COLUMNS-size)/2;drawRow=row;drawColumn=column;}
    public int health(){return health;}public int phase(){return phase;}public boolean isEnraged(){return phase>1;}
    public int row(){return row;}public int column(){return column;}public double drawRow(){return drawRow;}public double drawColumn(){return drawColumn;}
    public State state(){return state;}public Attack attack(){return attack;}public double clockRemaining(){return clock;}
    public String attackName(){return attack.name().replace('_',' ');}
    public List<Cell> warning(){return Collections.unmodifiableList(warning);}
    public boolean occupies(int r,int c){return r>=row&&r<row+size&&c>=column&&c<column+size;}
    public boolean contacts(int r,int c){return occupies(r,c)&&(BombermanBalance.CONTACT_ROWS[world()][r-row]&(1<<(c-column)))!=0;}
    public double defeatOpacity(){return defeatRemaining/BombermanBalance.DEFEAT_FADE;}
    public boolean fits(int r,int c,CampaignGame game){
        for(int y=r;y<r+size;y++)for(int x=c;x<c+size;x++)if(!game.walkable(y,x))return false;
        return true;
    }
    public void spawn(CampaignGame game){
        if(!fits(row,column,game))for(var c:game.interiorCells())if(fits(c.row(),c.column(),game)){row=c.row();column=c.column();break;}
        drawRow=row;drawColumn=column;
    }
    public double movementInterval(){return Math.max(BombermanBalance.MIN_BOSS_INTERVAL,BombermanBalance.BOSS_MOVE[world()]-(phase-1)*BombermanBalance.PHASE_MOVE_GAIN);}
    public double vulnerabilityDuration(){return BombermanBalance.VULNERABILITY[world()][phase-1];}
    protected abstract int world();
    protected abstract List<Attack> available();
    protected int phaseForHealth(){int result=1;for(double threshold:BombermanBalance.PHASE_THRESHOLDS[world()])if((double)health/maximumHealth<=threshold)result++;return result;}
    public boolean receiveExplosion(long id,CampaignGame game){
        if(state!=State.VULNERABLE||damageCooldown>1e-9||spentExplosions.contains(id))return false;
        spentExplosions.add(id);int before=phase;damage();
        phase=phaseForHealth();
        if(health>0&&phase>before){state=world()==2&&phase==3?State.TRANSFORMING:State.PHASE_TRANSITION;clock=BombermanBalance.PHASE_TRANSITION;}
        if(health>0&&world()==1&&phase>=2){var cells=game.fairPattern(game.rays(row+size/2,column+size/2,4));game.schedule(cells,.95+BombermanBalance.EXTRA_WARNING,.22,"SPARK");}
        return true;
    }
    public void damage(){if(state!=State.VULNERABLE||damageCooldown>1e-9)return;
        openingRemaining=clock;damageCooldown=BombermanBalance.BOSS_HIT_COOLDOWN;health--;state=health==0?State.DEFEATED:State.HURT;clock=BombermanBalance.BOSS_HURT;if(health==0)defeatRemaining=BombermanBalance.DEFEAT_FADE;}
    public void update(double dt,CampaignGame game){
        if(state==State.DEFEATED){defeatRemaining=Math.max(0,defeatRemaining-dt);return;}
        damageCooldown=Math.max(0,damageCooldown-dt);
        if(state==State.HURT)openingRemaining=Math.max(0,openingRemaining-dt);
        double a=Math.min(1,dt*15);drawRow+=(row-drawRow)*a;drawColumn+=(column-drawColumn)*a;
        clock-=dt;
        if(state==State.MOVING||state==State.DISENGAGING
                ||world()==1&&state==State.ATTACKING&&(attack==Attack.BARRAGE||attack==Attack.PROJECTILES||attack==Attack.CHAIN))move(dt,game);
        if(state==State.ATTACKING&&attack==Attack.CHARGE){movementClock-=dt;if(movementClock<=0){movementClock=BombermanBalance.CHARGE_STEP;int r=row+chargeRow,c=column+chargeColumn;if(fits(r,c,game)&&footprint(new Cell(r,c)).stream().noneMatch(v->game.refuge(v.row(),v.column()))){row=r;column=c;game.invalidateDanger();}}}
        if(clock>1e-9)return;
        switch(state){
            case MOVING->{select(game);plan(game,warning,0);state=State.TELEGRAPHING;clock=timing().warning();game.invalidateDanger();}
            case TELEGRAPHING->{attack(game,warning,0);state=State.ATTACKING;clock=timing().execution();}
            case ATTACKING->{warning.clear();state=State.RECOVERY;clock=timing().recovery();}
            case RECOVERY->{state=State.VULNERABLE;clock=vulnerabilityDuration();}
            case HURT->{
                if(openingRemaining>1e-9){state=State.VULNERABLE;clock=openingRemaining;}
                else {warning.clear();state=State.DISENGAGING;clock=BombermanBalance.POST_EXPOSURE_GRACE;}
            }
            case VULNERABLE,PHASE_TRANSITION,TRANSFORMING->{warning.clear();state=State.DISENGAGING;clock=BombermanBalance.POST_EXPOSURE_GRACE;}
            case DISENGAGING->{state=State.MOVING;clock=timing().cooldown();movementClock=0;blockedMoves=0;}
            default->{}
        }
    }
    private BombermanBalance.Timing timing(){
        var base=BombermanBalance.timing(attack);
        return new BombermanBalance.Timing(Math.max(1.05,base.warning()-(phase-1)*.06),base.execution(),base.recovery()*.65,
                Math.max(BombermanBalance.MIN_COOLDOWN,base.cooldown()*.8-(phase-1)*BombermanBalance.PHASE_COOLDOWN_GAIN),base.projectileSpeed());
    }
    public double stateProgress(){
        double duration=switch(state){
            case TELEGRAPHING->timing().warning();case ATTACKING->timing().execution();
            case RECOVERY->timing().recovery();case VULNERABLE->vulnerabilityDuration();
            case HURT->BombermanBalance.BOSS_HURT;case PHASE_TRANSITION,TRANSFORMING->BombermanBalance.PHASE_TRANSITION;
            case DEFEATED->BombermanBalance.DEFEAT_FADE;default->1;
        };
        return Math.max(0,Math.min(1,1-(state==State.DEFEATED?defeatRemaining:clock)/duration));
    }
    private void select(CampaignGame game){
        var options=new ArrayList<Attack>();
        for(Attack a:available())if(a!=previous){
            if(a==Attack.REDIRECT&&game.getBombs().stream().allMatch(game::hostile))continue;
            if(a==Attack.SUMMON&&!game.canSummon())continue;
            if(a==Attack.SKULLS&&!game.canDeploySkulls())continue;
            if(a==Attack.CHARGE&&Arrays.stream(GridNavigator.DIRECTIONS).noneMatch(d->fits(row+d[0],column+d[1],game)))continue;
            int weight=2;
            if(game.camping()&&(a==Attack.SLAM||a==Attack.DOUBLE_SLAM||a==Attack.LASERS||a==Attack.BARRAGE||a==Attack.DIVE))weight+=4;
            if(game.placementRepeats()>1&&(a==Attack.CLAW||a==Attack.REDIRECT||a==Attack.TELEPORT))weight+=5;
            if(game.capacity()>=5&&a==Attack.CHAIN)weight+=2;
            for(int i=0;i<weight;i++)options.add(a);
        }
        if(options.isEmpty())options.add(available().getFirst());
        game.beginAttack();attack=options.get(game.random().nextInt(options.size()));previous=attack;warning.clear();destination=null;
    }
    protected void move(double dt,CampaignGame game){
        movementClock-=dt;if(movementClock>0)return;movementClock=movementInterval();
        Cell start=new Cell(row,column),target=game.predictedPlayer(phase>=3?.55:.3);
        // Rank only reachable anchors. The closest geometric anchor may be in another lane behind bombs.
        var parents=new LinkedHashMap<Cell,Cell>();var queue=new ArrayDeque<Cell>();
        parents.put(start,null);queue.add(start);
        while(!queue.isEmpty()){
            Cell current=queue.remove();
            for(int[] d:GridNavigator.DIRECTIONS){
                Cell next=new Cell(current.row()+d[0],current.column()+d[1]);
                if(!parents.containsKey(next)&&fits(next.row(),next.column(),game)){parents.put(next,current);queue.add(next);}
            }
        }
        boolean evade=!game.danger().footprintSafe(row,column,size,.95)
                &&game.random().nextDouble()<BombermanBalance.BOSS_EVASION[world()];
        Cell best=null;double bestScore=Double.POSITIVE_INFINITY;
        for(Cell cell:parents.keySet()){
            if(cell.equals(start))continue;
            Cell step=cell;int steps=1;
            while(parents.get(step)!=null&&!parents.get(step).equals(start)){step=parents.get(step);steps++;}
            boolean safeStep=game.danger().footprintSafe(step.row(),step.column(),size,movementInterval()+.12);
            boolean safeGoal=game.danger().footprintSafe(cell.row(),cell.column(),size,.95);
            int distance=GridNavigator.distance(new Cell(cell.row()+size/2,cell.column()+size/2),target);
            double score=(evade?steps*.45:world()==0?distance:Math.abs(distance-(world()==1?4:3)))
                    +(safeStep?0:35)+(evade&&!safeGoal?30:0)+(cell.equals(previousAnchor)?1.8:0);
            if(world()==1)score+=Math.abs(cell.row()-target.row())<2?.6:0;
            if(score<bestScore){bestScore=score;best=cell;}
        }
        if(best!=null){
            while(parents.get(best)!=null&&!parents.get(best).equals(start))best=parents.get(best);
            previousAnchor=start;row=best.row();column=best.column();blockedMoves=0;game.invalidateDanger();
        }else if(++blockedMoves>=2&&state==State.MOVING){
            // A fully blocked footprint still attacks rather than repeating an impossible movement forever.
            clock=Math.min(clock,.12);
        }
    }
    private List<Cell> area(Cell center,int radius,CampaignGame game){
        var result=new ArrayList<Cell>();for(int r=center.row()-radius;r<=center.row()+radius;r++)for(int c=center.column()-radius;c<=center.column()+radius;c++)if(game.arena().open(r,c))result.add(new Cell(r,c));return result;
    }
    protected void plan(CampaignGame game,List<Cell> cells,int cycle){
        cells.clear();Cell target=game.predictedPlayer(phase>=2?.65:.35),center=new Cell(row+size/2,column+size/2);
        switch(attack){
            case SLAM,DOUBLE_SLAM->cells.addAll(area(target,1,game));
            case DIVE->{destination=landingNear(target,game,false);cells.addAll(area(target,1,game));if(destination!=null)cells.addAll(footprint(destination));}
            case CHARGE->{
                double best=Double.NEGATIVE_INFINITY;
                for(int[] d:GridNavigator.DIRECTIONS){
                    int length=0;
                    while(length<6&&fits(row+d[0]*(length+1),column+d[1]*(length+1),game))length++;
                    if(length==0)continue;
                    int approach=GridNavigator.distance(center,target)-GridNavigator.distance(
                            new Cell(center.row()+d[0]*length,center.column()+d[1]*length),target);
                    double score=approach+length*.3;
                    if(score>best){best=score;chargeRow=d[0];chargeColumn=d[1];}
                }
                int r=row,c=column;
                for(int i=0;i<6;i++){r+=chargeRow;c+=chargeColumn;if(!fits(r,c,game))break;cells.addAll(footprint(new Cell(r,c)));}
            }
            case SHOCKWAVE,SPARKS,PROJECTILES->{for(int[] d:GridNavigator.DIRECTIONS)for(int i=1;i<=6;i++){int r=center.row()+d[0]*i,c=center.column()+d[1]*i;if(!game.arena().open(r,c))break;cells.add(new Cell(r,c));}}
            case DEBRIS->{var spots=new ArrayList<>(game.interiorCells().stream().filter(c->game.walkable(c.row(),c.column())).toList());Collections.shuffle(spots,game.random());cells.addAll(spots.subList(0,Math.min(7,spots.size())));cells.add(target);}
            case BARRAGE,CHAIN->cells.addAll(game.strategicBombCells(phase>=3?4:3));
            case CLAW,REDIRECT->{cells.addAll(area(target,1,game));for(Bomb b:game.getBombs())if(!game.hostile(b))cells.add(new Cell(b.getRow(),b.getColumn()));}
            case CROSS->cross(cells,world()==2?target.row():center.row(),world()==2?target.column():center.column(),4+phase*2,game);
            case TELEPORT->{destination=landingNear(target,game,true);if(destination!=null)cells.addAll(footprint(destination));}
            case LASERS,ULTIMATE->{int r=target.row(),c=target.column();for(int x=1;x<ArenaMap.COLUMNS-1;x++)if(game.arena().open(r,x))cells.add(new Cell(r,x));for(int y=1;y<ArenaMap.ROWS-1;y++)if(game.arena().open(y,c))cells.add(new Cell(y,c));}
            case REMOTE->{for(Bomb b:game.getBombs())if(game.hostile(b))cells.addAll(game.explosionCells(b));if(cells.isEmpty())cells.addAll(game.strategicBombCells(3));}
            case SKULLS->cells.addAll(game.strategicBombCells(3));
            case SUMMON->cells.addAll(game.interiorCells().stream().filter(c->game.enemyWalkable(c.row(),c.column(),null)&&GridNavigator.distance(c,game.playerCell())>=4).limit(3).toList());
        }
        if(attack!=Attack.TELEPORT&&attack!=Attack.BARRAGE&&attack!=Attack.CHAIN&&attack!=Attack.SUMMON&&attack!=Attack.SKULLS){var fair=game.fairPattern(cells);cells.clear();cells.addAll(fair);}
    }
    private List<Cell> footprint(Cell start){var result=new ArrayList<Cell>();for(int r=start.row();r<start.row()+size;r++)for(int c=start.column();c<start.column()+size;c++)result.add(new Cell(r,c));return result;}
    private Cell landingNear(Cell target,CampaignGame game,boolean teleport){
        return game.interiorCells().stream().filter(c->fits(c.row(),c.column(),game)&&!footprint(c).contains(game.playerCell())&&footprint(c).stream().noneMatch(v->game.refuge(v.row(),v.column()))
            &&game.danger().footprintSafe(c.row(),c.column(),size,1.3))
            .min(Comparator.comparingDouble(c->Math.abs(GridNavigator.distance(new Cell(c.row()+size/2,c.column()+size/2),target)-(teleport?4:2))+game.random().nextDouble()*.2)).orElse(null);
    }
    protected void attack(CampaignGame game,List<Cell> cells,int cycle){
        switch(attack){
            case BARRAGE,CHAIN->{for(Cell c:cells)game.hostileBomb(c.row(),c.column(),world()==2);if(attack==Attack.CHAIN){var rays=new ArrayList<Cell>();for(Bomb b:game.getBombs())if(game.hostile(b))rays.addAll(game.explosionCells(b));game.schedule(game.fairPattern(rays),.9,.25,"CHAIN");}}
            case CLAW->{game.redirectBombs();game.hostileBlast(cells);}
            case REDIRECT->game.redirectBombs();
            case TELEPORT,DIVE->{if(destination!=null&&fits(destination.row(),destination.column(),game)&&!footprint(destination).contains(game.playerCell())){row=destination.row();column=destination.column();if(attack==Attack.TELEPORT){drawRow=row;drawColumn=column;}}if(attack==Attack.DIVE)game.hostileBlast(cells);}
            case SKULLS->game.deploySkulls(cells);
            case SUMMON->game.summonGhosts();
            case REMOTE->{boolean any=game.getBombs().stream().anyMatch(game::hostile);if(any)game.detonateHostile();else for(Cell c:cells)game.hostileBomb(c.row(),c.column(),true);}
            case SHOCKWAVE,SPARKS,PROJECTILES->{Cell center=new Cell(row+size/2,column+size/2);for(Cell c:cells)game.schedule(List.of(c),GridNavigator.distance(c,center)/timing().projectileSpeed(),.2,attack==Attack.SHOCKWAVE?"WAVE":attack==Attack.SPARKS?"SPARK":"PROJECTILE");}
            case LASERS,ULTIMATE->{int i=0;for(Cell c:cells)game.schedule(List.of(c),((i++)%5)*.16,.22,"LASER");
                if(attack==Attack.ULTIMATE){for(Cell c:game.strategicBombCells(2))game.hostileBomb(c.row(),c.column(),false);game.summonGhosts();}}
            case DEBRIS->{int i=0;for(Cell c:cells)game.schedule(List.of(c),(i++%3)*.18,.3,"DEBRIS");}
            case DOUBLE_SLAM->{game.hostileBlast(cells);var second=game.fairPattern(area(game.predictedPlayer(.75),1,game));game.schedule(second,.85+BombermanBalance.EXTRA_WARNING,.3,"SLAM");}
            case CHARGE->movementClock=0;
            default->game.hostileBlast(cells);
        }
        if(world()==1&&phase>=3&&attack==Attack.CROSS)game.schedule(game.fairPattern(game.rays(row+size/2,column+size/2,5)),.7+BombermanBalance.EXTRA_WARNING,.2,"PROJECTILE");
        if(world()==2&&phase>=3&&attack==Attack.TELEPORT)game.schedule(game.fairPattern(game.rays(row+size/2,column+size/2,5)),.85+BombermanBalance.EXTRA_WARNING,.25,"CROSS");
    }
    protected void cross(List<Cell> cells,int r,int c,int range,CampaignGame game){cells.addAll(game.rays(r,c,range));}
}
