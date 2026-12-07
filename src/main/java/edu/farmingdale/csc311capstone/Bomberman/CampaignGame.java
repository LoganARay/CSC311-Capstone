package edu.farmingdale.csc311capstone.Bomberman;

import java.util.*;

public final class CampaignGame extends BombermanGame {
    public enum Mode {
        STORY("Story","Twelve stages. Three lives. Permanent equipment carries between worlds."),
        TIME_ATTACK("Time Attack","Three timed challenges. Clear enemies and reach the portal."),
        BOSS_RUSH("Boss Rush","Three bosses. Three lives. Start with 3 bombs, range 4, speed 2 and Kick. Crate upgrades carry forward.");
        public final String label,description;
        Mode(String l,String d){label=l;description=d;} public String toString(){return label;}
        int stageCount(){return this==STORY?12:3;}
    }
    enum Assistance { INVINCIBILITY, UNLIMITED_LIVES, UNLIMITED_BOMBS, MAXIMUM_EQUIPMENT }
    public enum Upgrade { EXTRA_BOMB, EXPLOSION_EXPANDER, MAXIMUM_EXPLOSION, ACCELERATOR, REMOTE_CONTROL, KICK, SKULL }
    public enum Skull { SLOW, HASTE, REVERSE, FORCED_BOMBS, NO_BOMBS, INVISIBLE, SHORT_FIRE }
    public record Blast(int row,int column,boolean hostile,double expires,long source,String kind) {}
    public record Hazard(Boss.Cell cell,double at,double duration,String kind,long source) {}
    public static final class BombMotion {
        public int dr,dc; double clock,flight,fromRow,fromColumn,age; boolean remote,playerKicked,pending; final int range;
        BombMotion(int radius,boolean remote){range=radius;this.remote=remote;}
        public boolean airborne(){return flight>0;}
        public double progress(){return 1-flight/BombermanBalance.THROW_DURATION;}
    }
    private final Mode mode;
    private ArenaMap arena; private Player runner; private Boss boss;
    private final List<Bomb> activeBombs=new ArrayList<>();
    private final Set<Bomb> hostileBombs=Collections.newSetFromMap(new IdentityHashMap<>());
    private final Map<Bomb,BombMotion> motions=new IdentityHashMap<>();
    private final List<Blast> blasts=new ArrayList<>();
    private final List<Hazard> hazards=new ArrayList<>();
    private final List<ArenaEnemy> enemies=new ArrayList<>();
    private final Map<Boss.Cell,Upgrade> upgrades=new HashMap<>(),hidden=new HashMap<>(),pendingPickups=new HashMap<>();
    private final EnumSet<Upgrade> unlocked=EnumSet.noneOf(Upgrade.class);
    private final EnumSet<Assistance> assistance=EnumSet.noneOf(Assistance.class);
    private final Random random=new Random(311);
    private int stage,score,lives,range,capacity,speed,kills,pickups,dr=1,dc,placementRepeats,totalSummons,skullsDeployed;
    private Boss.Cell lastPlacement,refuge;
    private double refugeUntil;
    private boolean running,paused,clear,victory;
    private double elapsed,timeRemaining,invulnerability,skullRemaining,forcedClock,historyClock,dangerClock;
    private Skull skull;private DangerField danger;
    private final ArrayDeque<Boss.Cell> history=new ArrayDeque<>();
    private long sequence;
    private double drawRow=1,drawColumn=1;
    public CampaignGame(Mode mode){this.mode=Objects.requireNonNull(mode);resetGame();}
    CampaignGame(Mode mode,int encounter){this(mode);stage=encounter;prepare();}
    public Mode mode(){return mode;} public ArenaMap arena(){return arena;} public Boss boss(){return boss;}
    public List<ArenaEnemy> enemies(){return Collections.unmodifiableList(enemies);}
    public List<Blast> blasts(){return Collections.unmodifiableList(blasts);}
    public List<Hazard> hazards(){return Collections.unmodifiableList(hazards);}
    public Map<Boss.Cell,Upgrade> upgrades(){return Collections.unmodifiableMap(upgrades);}
    Map<Boss.Cell,Upgrade> hidden(){return Collections.unmodifiableMap(hidden);}
    public int lives(){return lives;}
    public int capacity(){return assistance.contains(Assistance.MAXIMUM_EQUIPMENT)?BombermanBalance.MAX_BOMBS:capacity;}
    public int speed(){return assistance.contains(Assistance.MAXIMUM_EQUIPMENT)?BombermanBalance.MAX_SPEED:speed;}
    public int kills(){return kills;}public int pickups(){return pickups;}
    public boolean unlocked(Upgrade u){return unlocked.contains(u)
            ||assistance.contains(Assistance.MAXIMUM_EQUIPMENT)&&(u==Upgrade.KICK||u==Upgrade.REMOTE_CONTROL);}
    void setAssistance(Set<Assistance> options){
        boolean hadRemote=unlocked(Upgrade.REMOTE_CONTROL);
        assistance.clear();assistance.addAll(options);
        if(hadRemote&&!unlocked(Upgrade.REMOTE_CONTROL)){
            motions.forEach((bomb,motion)->{if(!hostile(bomb))motion.remote=false;});
            invalidateDanger();
        }
    }
    public Skull skull(){return skull;}public double skullRemaining(){return skullRemaining;}
    public double moveInterval(){return skull==Skull.SLOW?BombermanBalance.SLOW_INTERVAL:skull==Skull.HASTE?BombermanBalance.HASTE_INTERVAL:BombermanBalance.PLAYER_INTERVALS[speed()];}
    public double elapsed(){return elapsed;}public double remaining(){return timeRemaining;}
    public int world(){return mode==Mode.STORY?(stage-1)/4:stage-1;}
    public String worldName(){return new String[]{"Meadow","Ember Foundry","Frost Ruins"}[world()];}
    public boolean exitOpen(){return boss==null?enemies.isEmpty():boss.health()==0;}
    public boolean hostile(Bomb b){return hostileBombs.contains(b);}public boolean remote(Bomb b){return motions.get(b)!=null&&motions.get(b).remote;}
    public BombMotion motion(Bomb b){return motions.get(b);}public boolean hurt(){return invulnerability>0;}
    public int totalStages(){return mode.stageCount();}
    public Random random(){return random;}public Boss.Cell playerCell(){return new Boss.Cell(runner.getRow(),runner.getColumn());}
    public double drawRow(){return drawRow;}public double drawColumn(){return drawColumn;}
    public int facingRow(){return dr;}public int facingColumn(){return dc;}
    public int placementRepeats(){return placementRepeats;}
    @Override public int getLevel(){return stage;}@Override public int getRange(){return skull==Skull.SHORT_FIRE?1:permanentRange();}
    public int permanentRange(){return assistance.contains(Assistance.MAXIMUM_EQUIPMENT)?BombermanBalance.MAX_RANGE:range;}
    @Override public int getScore(){return score;}@Override public Player getPlayer(){return runner;}@Override public ArenaMap getMap(){return arena;}
    @Override public List<Bomb> getBombs(){return Collections.unmodifiableList(activeBombs);}
    @Override public boolean isRunning(){return running;}@Override public boolean isPaused(){return paused;}@Override public boolean isGameOver(){return lives==0;}
    @Override public boolean hasWon(){return victory;}@Override public boolean isLevelCleared(){return clear;}@Override public boolean hasShield(){return false;}
    @Override public boolean isEnemyAlive(){return !enemies.isEmpty();}@Override public double getEnemyFallRemaining(){return 0;}
    @Override public double getBlastRemaining(){return blasts.isEmpty()?0:Math.max(0,blasts.getFirst().expires()-elapsed);}
    @Override public List<int[]> getExplosionCells(){return blasts.stream().map(b->new int[]{b.row(),b.column()}).toList();}
    @Override public void resetGame(){
        stage=1;score=0;lives=BombermanBalance.LIVES;range=mode==Mode.BOSS_RUSH?BombermanBalance.RUSH_RANGE:1;capacity=mode==Mode.BOSS_RUSH?BombermanBalance.RUSH_CAPACITY:1;speed=mode==Mode.BOSS_RUSH?BombermanBalance.RUSH_SPEED:0;kills=pickups=0;
        elapsed=0;victory=false;unlocked.clear();if(mode==Mode.BOSS_RUSH)unlocked.add(Upgrade.KICK);random.setSeed(311);sequence=0;prepare();
    }
    private void prepare(){
        boolean bossStage=mode==Mode.BOSS_RUSH||mode==Mode.STORY&&stage%4==0;
        arena=new ArenaMap(mode==Mode.TIME_ATTACK?stage*3:stage,bossStage,world());runner=new Player(1,1);drawRow=drawColumn=1;
        activeBombs.clear();hostileBombs.clear();motions.clear();blasts.clear();hazards.clear();enemies.clear();upgrades.clear();hidden.clear();pendingPickups.clear();history.clear();
        skull=null;skullRemaining=0;danger=null;dangerClock=0;totalSummons=0;skullsDeployed=0;refuge=null;refugeUntil=0;lastPlacement=null;placementRepeats=0;
        boss=bossStage?switch(world()){case 0->new CrabBoss();case 1->new BalloonBoss();default->new GhostBoss();}:null;
        if(boss!=null)boss.spawn(this);
        else {
            int count=mode==Mode.TIME_ATTACK?BombermanBalance.TIME_ATTACK_ENEMIES[world()]:BombermanBalance.STORY_ENEMIES[world()][(stage-1)%4];
            List<Boss.Cell> spots=interiorCells().stream().filter(c->arena.tiles()[c.row()][c.column()]!=GameMap.WALL&&GridNavigator.distance(c,playerCell())>=7).collect(java.util.stream.Collectors.toCollection(ArrayList::new));
            Collections.shuffle(spots,random);
            for(int i=0;i<count&&!spots.isEmpty();i++){
                var cell=spots.removeFirst();arena.tiles()[cell.row()][cell.column()]=GameMap.EMPTY;
                var type=ArenaEnemy.Type.values()[Math.min(world(),i%3)];enemies.add(new ArenaEnemy(type,cell.row(),cell.column()));
                for(int[] d:GridNavigator.DIRECTIONS)if(arena.inside(cell.row()+d[0],cell.column()+d[1])&&arena.tiles()[cell.row()+d[0]][cell.column()+d[1]]!=GameMap.WALL){arena.tiles()[cell.row()+d[0]][cell.column()+d[1]]=GameMap.EMPTY;break;}
            }
        }
        seedPickups(bossStage);timeRemaining=180-(stage-1)*20;running=false;paused=false;clear=false;invulnerability=2;
    }
    public List<Boss.Cell> interiorCells(){
        var cells=new ArrayList<Boss.Cell>();for(int r=1;r<ArenaMap.ROWS-1;r++)for(int c=1;c<ArenaMap.COLUMNS-1;c++)cells.add(new Boss.Cell(r,c));return cells;
    }
    private Map<Upgrade,Integer> stageWeights(){
        var weights=new EnumMap<Upgrade,Integer>(Upgrade.class);
        for(var u:List.of(Upgrade.EXTRA_BOMB,Upgrade.EXPLOSION_EXPANDER,Upgrade.ACCELERATOR,Upgrade.SKULL))weights.put(u,BombermanBalance.weight(u));
        if(world()>=1)weights.put(Upgrade.KICK,BombermanBalance.weight(Upgrade.KICK));
        if(world()>=2)for(var u:List.of(Upgrade.REMOTE_CONTROL,Upgrade.MAXIMUM_EXPLOSION))weights.put(u,BombermanBalance.weight(u));
        return weights;
    }
    public Map<Upgrade,Integer> upgradeWeights(){
        var weights=stageWeights();weights.entrySet().removeIf(e->!eligible(e.getKey()));return weights;
    }
    private boolean eligible(Upgrade u){return switch(u){
        case EXTRA_BOMB->capacity<Math.min(BombermanBalance.MAX_BOMBS,(boss==null?BombermanBalance.SUPPLY_BOMBS:BombermanBalance.BOSS_SUPPLY_BOMBS)[world()]);case EXPLOSION_EXPANDER->range<Math.min(BombermanBalance.MAX_RANGE,(boss==null?BombermanBalance.SUPPLY_FIRE:BombermanBalance.BOSS_SUPPLY_FIRE)[world()]);case MAXIMUM_EXPLOSION->range<BombermanBalance.MAX_RANGE;
        case ACCELERATOR->speed<(boss==null?BombermanBalance.SUPPLY_SPEED:BombermanBalance.BOSS_SUPPLY_SPEED)[world()];case SKULL->true;default->!unlocked.contains(u);};}
    private Upgrade weighted(){
        var weights=stageWeights();int total=weights.values().stream().mapToInt(i->i).sum();if(total==0)return null;
        int roll=random.nextInt(total);for(var e:weights.entrySet()){roll-=e.getValue();if(roll<0)return eligible(e.getKey())?e.getKey():null;}return null;
    }
    private void seedPickups(boolean bossStage){
        if(bossStage){seedBossPickups();return;}
        var crates=interiorCells().stream().filter(c->arena.tiles()[c.row()][c.column()]==GameMap.BLOCK).collect(java.util.stream.Collectors.toCollection(ArrayList::new));
        crates.sort(Comparator.comparingInt(c->GridNavigator.distance(c,playerCell())));
        double chance=switch(world()){case 0->BombermanBalance.DROP_EARLY;case 1->BombermanBalance.DROP_MIDDLE;default->BombermanBalance.DROP_LATE;};
        for(var cell:crates)if(random.nextDouble()<chance){Upgrade u=weighted();if(u!=null)hidden.put(cell,u);}
        // Regular stages guarantee their world's introductions, still hidden in real crates.
        List<Upgrade> guaranteed=world()==0?List.of(Upgrade.EXTRA_BOMB,Upgrade.EXPLOSION_EXPANDER,Upgrade.ACCELERATOR)
            :world()==1?List.of(Upgrade.KICK):List.of(Upgrade.REMOTE_CONTROL,Upgrade.MAXIMUM_EXPLOSION);
        int i=0;for(var u:guaranteed)if(eligible(u)&&i<crates.size())hidden.put(crates.get(i++),u);
    }
    private boolean accessibleCrate(Boss.Cell cell){
        return !boss.occupies(cell.row(),cell.column())&&!GridNavigator.path(playerCell(),c->GridNavigator.distance(c,cell)==1,
            c->arena.open(c.row(),c.column())&&!boss.occupies(c.row(),c.column())).isEmpty();
    }
    private void seedBossPickups(){
        var choices=interiorCells().stream().filter(c->arena.tiles()[c.row()][c.column()]==GameMap.BLOCK&&accessibleCrate(c))
            .sorted(Comparator.comparingInt(c->GridNavigator.distance(c,playerCell()))).collect(java.util.stream.Collectors.toCollection(ArrayList::new));
        var benefits=new ArrayList<>(List.of(Upgrade.EXTRA_BOMB,Upgrade.EXPLOSION_EXPANDER,Upgrade.ACCELERATOR));
        if(world()>=2)benefits.add(Upgrade.REMOTE_CONTROL);
        int index=0;
        for(var u:benefits)if(eligible(u)){
            if(index>=choices.size()){
                var extra=interiorCells().stream().filter(c->arena.open(c.row(),c.column())&&GridNavigator.distance(c,playerCell())>=4
                    &&!c.equals(ArenaMap.exit())&&!boss.occupies(c.row(),c.column())&&(c.row()==2||c.column()==2||c.row()==ArenaMap.ROWS-3||c.column()==ArenaMap.COLUMNS-3))
                    .filter(this::accessibleCrate).findFirst();
                if(extra.isEmpty())break;var cell=extra.get();arena.tiles()[cell.row()][cell.column()]=GameMap.BLOCK;choices.add(cell);
            }
            hidden.put(choices.get(index++),u);
        }
    }
    private boolean safePickupCell(Boss.Cell cell){
        return arena.open(cell.row(),cell.column())&&(boss==null||boss.health()==0||!boss.occupies(cell.row(),cell.column()))
            &&!damaging(cell.row(),cell.column(),true)&&hazards.stream().noneMatch(h->h.cell().equals(cell)&&h.at()<elapsed+.7);
    }
    private void revealPendingPickups(){
        for(var entry:List.copyOf(pendingPickups.entrySet()))if(safePickupCell(entry.getKey())){upgrades.put(entry.getKey(),entry.getValue());pendingPickups.remove(entry.getKey());}
    }
    @Override public void startGame(){if(clear){stage++;prepare();}if(!victory&&lives>0){running=true;paused=false;}}
    @Override public void pauseGame(){if(running){running=false;paused=true;}}
    Bomb bombAt(int r,int c){return activeBombs.stream().filter(b->b.getRow()==r&&b.getColumn()==c&&!motions.get(b).airborne()).findFirst().orElse(null);}
    boolean walkable(int r,int c){return arena.open(r,c)&&bombAt(r,c)==null;}
    boolean enemyWalkable(int r,int c,ArenaEnemy self){return walkable(r,c)&&enemies.stream().noneMatch(e->e!=self&&e.row==r&&e.column==c)
        &&(boss==null||boss.health()==0||!boss.occupies(r,c));}
    @Override public void movePlayer(int deltaRow,int deltaColumn){
        if(!running||Math.abs(deltaRow)+Math.abs(deltaColumn)!=1)return;
        if(skull==Skull.REVERSE){deltaRow=-deltaRow;deltaColumn=-deltaColumn;}dr=deltaRow;dc=deltaColumn;
        int r=runner.getRow()+deltaRow,c=runner.getColumn()+deltaColumn;
        Bomb b=bombAt(r,c);
        if(b!=null&&unlocked(Upgrade.KICK)&&slideBomb(b,deltaRow,deltaColumn)){invalidateDanger();}
        if(!walkable(r,c))return;
        runner.setRow(r);runner.setColumn(c);
        Upgrade u=upgrades.remove(new Boss.Cell(r,c));if(u!=null)collect(u);
        checkDamage();checkExit();
    }
    public void collect(Upgrade u){
        if(u==null)return;pickups++;
        switch(u){
            case EXTRA_BOMB->capacity=Math.min(BombermanBalance.MAX_BOMBS,capacity+1);
            case EXPLOSION_EXPANDER->range=Math.min(BombermanBalance.MAX_RANGE,range+1);
            case MAXIMUM_EXPLOSION->range=BombermanBalance.MAX_RANGE;
            case ACCELERATOR->speed=Math.min(BombermanBalance.MAX_SPEED,speed+1);
            case SKULL->{score+=BombermanBalance.SKULL_POINTS;skull=Skull.values()[random.nextInt(Skull.values().length)];skullRemaining=BombermanBalance.SKULL_DURATION;}
            default->unlocked.add(u);
        }
    }
    @Override public void placeBomb(){
        if(running&&skull!=Skull.NO_BOMBS&&(assistance.contains(Assistance.UNLIMITED_BOMBS)
                ||activeBombs.stream().filter(b->!hostile(b)).count()<capacity())&&walkable(runner.getRow(),runner.getColumn())){
            var cell=playerCell();placementRepeats=lastPlacement!=null&&GridNavigator.distance(lastPlacement,cell)<=2?placementRepeats+1:0;lastPlacement=cell;
            addBomb(cell.row(),cell.column(),false,getRange(),unlocked(Upgrade.REMOTE_CONTROL));
        }
    }
    private void addBomb(int r,int c,boolean hostile,int radius,boolean remote){Bomb b=new Bomb(r,c,BombermanBalance.FUSE);activeBombs.add(b);motions.put(b,new BombMotion(radius,remote));if(hostile)hostileBombs.add(b);invalidateDanger();}
    public void hostileBomb(int r,int c){hostileBomb(r,c,false);}
    public void hostileBomb(int r,int c,boolean remote){
        if(walkable(r,c)&&hostileBombs.size()<BombermanBalance.MAX_HOSTILE_BOMBS)addBomb(r,c,true,2+world()/2,remote);
    }
    public void detonateRemote(){if(running&&unlocked(Upgrade.REMOTE_CONTROL))for(Bomb b:List.copyOf(activeBombs))if(!hostile(b)&&remote(b)){if(motions.get(b).airborne())motions.get(b).pending=true;else detonate(b);}}
    public void detonateHostile(){for(Bomb b:List.copyOf(activeBombs))if(hostile(b)){if(motions.get(b).airborne())motions.get(b).pending=true;else detonate(b);}}
    boolean transportOpen(int r,int c,Bomb self){return arena.open(r,c)&&activeBombs.stream().noneMatch(b->b!=self&&b.getRow()==r&&b.getColumn()==c)
        &&!playerCell().equals(new Boss.Cell(r,c))&&enemies.stream().noneMatch(e->e.row==r&&e.column==c)&&(boss==null||!boss.occupies(r,c)||boss.health()==0);}
    boolean slideBomb(Bomb b,int dr,int dc){
        var m=motions.get(b);int r=b.getRow()+dr,c=b.getColumn()+dc;
        if(m==null||m.airborne()||!transportOpen(r,c,b))return false;
        b.setRow(r);b.setColumn(c);m.dr=dr;m.dc=dc;m.playerKicked=true;m.clock=BombermanBalance.KICK_INTERVAL;invalidateDanger();return true;
    }
    public void stopBombs(){if(running)for(var e:motions.entrySet())if(e.getValue().playerKicked){e.getValue().dr=0;e.getValue().dc=0;}invalidateDanger();}
    boolean throwBomb(Bomb b,int dr,int dc){
        var m=motions.get(b);if(m==null||m.airborne())return false;
        Boss.Cell landing=null;
        for(int n=1;n<=4;n++){int r=b.getRow()+dr*n,c=b.getColumn()+dc*n;if(!arena.inside(r,c)||r==0||c==0||r==ArenaMap.ROWS-1||c==ArenaMap.COLUMNS-1)break;if(transportOpen(r,c,b))landing=new Boss.Cell(r,c);}
        if(landing==null)return false;
        m.fromRow=b.getRow();m.fromColumn=b.getColumn();m.flight=BombermanBalance.THROW_DURATION;m.dr=m.dc=0;
        b.setRow(landing.row());b.setColumn(landing.column());invalidateDanger();return true;
    }
    public void redirectBombs(){
        for(Bomb b:List.copyOf(activeBombs))if(!hostile(b)&&boss!=null&&Math.abs(b.getRow()-boss.row())+Math.abs(b.getColumn()-boss.column())<boss.size+4){
            var target=predictedPlayer(.55);int rd=Integer.signum(target.row()-b.getRow()),cd=Integer.signum(target.column()-b.getColumn());
            if(Math.abs(target.column()-b.getColumn())>Math.abs(target.row()-b.getRow()))rd=0;else cd=0;
            if(rd!=0||cd!=0)throwBomb(b,rd,cd);break;
        }
    }
    private void updateBombs(double dt){
        for(Bomb b:List.copyOf(activeBombs)){
            var m=motions.get(b);if(m==null)continue;m.age+=dt;if(hostile(b)&&m.remote&&m.age>BombermanBalance.HOSTILE_REMOTE_TIMEOUT)m.remote=false;if(!m.remote)b.update(dt);
            if(m.flight>0){m.flight=Math.max(0,m.flight-dt);if(m.flight==0&&!transportOpen(b.getRow(),b.getColumn(),b)){
                var fallback=interiorCells().stream().filter(c->transportOpen(c.row(),c.column(),b)).min(Comparator.comparingInt(c->GridNavigator.distance(c,new Boss.Cell(b.getRow(),b.getColumn()))));
                if(fallback.isPresent()){b.setRow(fallback.get().row());b.setColumn(fallback.get().column());}else {m.flight=.05;continue;}
            }}else if(m.dr!=0||m.dc!=0){m.clock-=dt;if(m.clock<=0){m.clock+=BombermanBalance.KICK_INTERVAL;int r=b.getRow()+m.dr,c=b.getColumn()+m.dc;if(transportOpen(r,c,b)){b.setRow(r);b.setColumn(c);invalidateDanger();}else m.dr=m.dc=0;}}
            if(!m.airborne()&&(m.pending||b.isReadyToExplode()||damaging(b.getRow(),b.getColumn(),true)))detonate(b);
        }
    }
    public List<Boss.Cell> explosionCells(Bomb b){return rays(b.getRow(),b.getColumn(),motions.get(b).range);}
    public List<Boss.Cell> rays(int row,int col,int radius){
        var cells=new ArrayList<Boss.Cell>();cells.add(new Boss.Cell(row,col));
        for(int[] d:GridNavigator.DIRECTIONS)for(int i=1;i<=radius;i++){
            int r=row+d[0]*i,c=col+d[1]*i;if(!arena.inside(r,c)||arena.tiles()[r][c]==GameMap.WALL)break;
            cells.add(new Boss.Cell(r,c));if(arena.tiles()[r][c]==GameMap.BLOCK)break;
        }return cells;
    }
    private void destroy(Boss.Cell cell,boolean friendly){
        if(arena.tiles()[cell.row()][cell.column()]!=GameMap.BLOCK)return;
        arena.tiles()[cell.row()][cell.column()]=GameMap.EMPTY;if(friendly)score+=50;
        Upgrade u=hidden.remove(cell);if(u!=null){if(!eligible(u))u=boss==null?weighted():upgradeWeights().keySet().stream().filter(v->v!=Upgrade.SKULL).findFirst().orElse(null);if(u!=null)pendingPickups.put(cell,u);}
    }
    private void detonate(Bomb b){
        if(!activeBombs.contains(b))return;
        var cells=explosionCells(b);boolean hostile=hostileBombs.remove(b);activeBombs.remove(b);motions.remove(b);long id=++sequence;
        for(var cell:cells){destroy(cell,!hostile);blasts.add(new Blast(cell.row(),cell.column(),hostile,elapsed+BombermanBalance.FLAME,id,"FIRE"));}
        for(Bomb other:List.copyOf(activeBombs))if(motions.containsKey(other)&&!motions.get(other).airborne()&&cells.contains(new Boss.Cell(other.getRow(),other.getColumn())))detonate(other);
        invalidateDanger();damageBoss();
    }
    public void hostileBlast(List<Boss.Cell> cells){emit(cells,BombermanBalance.FLAME,++sequence,"IMPACT");}
    private void emit(List<Boss.Cell> cells,double duration,long id,String kind){
        for(var c:cells)if(arena.inside(c.row(),c.column())&&arena.tiles()[c.row()][c.column()]!=GameMap.WALL){destroy(c,false);blasts.add(new Blast(c.row(),c.column(),true,elapsed+duration,id,kind));}invalidateDanger();
    }
    public void schedule(List<Boss.Cell> cells,double delay,double duration,String kind){
        long id=++sequence;for(var c:cells)if(arena.open(c.row(),c.column())&&!refuge(c.row(),c.column())&&hazards.size()<BombermanBalance.MAX_HAZARDS)hazards.add(new Hazard(c,elapsed+delay,duration,kind,id));invalidateDanger();
    }
    public void beginAttack(){refuge=null;refugeUntil=0;}
    public List<Boss.Cell> fairPattern(List<Boss.Cell> input){
        var cells=new ArrayList<>(new LinkedHashSet<>(input));cells.removeIf(c->!arena.inside(c.row(),c.column())||arena.tiles()[c.row()][c.column()]==GameMap.WALL);
        var path=GridNavigator.path(playerCell(),c->GridNavigator.distance(c,playerCell())>=3&&walkable(c.row(),c.column())&&!cells.contains(c),c->walkable(c.row(),c.column())&&(boss==null||!boss.occupies(c.row(),c.column()))&&danger().safe(c.row(),c.column(),.5,.5));
        if(path.isEmpty())path=GridNavigator.path(playerCell(),c->GridNavigator.distance(c,playerCell())>=3,c->walkable(c.row(),c.column())&&(boss==null||!boss.occupies(c.row(),c.column())));
        if(path.isEmpty())cells.remove(playerCell());
        else {
            // Warnings allow travel through soon-dangerous tiles. Preserve a reachable destination,
            // not the player's current tile: camping must still be punished.
            var refuge=path.get(Math.min(path.size()-1,Math.max(1,Math.min(3,(int)(.65/moveInterval())))));
            if(this.refuge==null||elapsed>=refugeUntil){this.refuge=refuge;refugeUntil=elapsed+4.5;}cells.remove(this.refuge);
        }
        return cells;
    }
    public boolean refuge(int r,int c){return elapsed<refugeUntil&&refuge!=null&&refuge.row()==r&&refuge.column()==c;}
    public List<Boss.Cell> strategicBombCells(int count){
        var predicted=predictedPlayer(.7);var spots=interiorCells().stream().filter(c->walkable(c.row(),c.column())&&GridNavigator.distance(c,playerCell())>=2
            &&(boss==null||!boss.occupies(c.row(),c.column()))).sorted(Comparator.comparingInt(c->GridNavigator.distance(c,predicted))).toList();
        var chosen=new ArrayList<Boss.Cell>();
        for(var candidate:spots){
            if(chosen.size()>=count)break;
            if(refuge!=null&&elapsed<refugeUntil&&rays(candidate.row(),candidate.column(),3).contains(refuge))continue;
            var threats=new ArrayList<Boss.Cell>();for(var c:chosen)threats.addAll(rays(c.row(),c.column(),3));threats.addAll(rays(candidate.row(),candidate.column(),3));
            var escape=GridNavigator.path(playerCell(),c->!threats.contains(c)&&GridNavigator.distance(c,playerCell())>=2,
                c->walkable(c.row(),c.column())&&!chosen.contains(c)&&!candidate.equals(c)&&(boss==null||!boss.occupies(c.row(),c.column()))&&danger().safe(c.row(),c.column(),.7,.6));
            if(!escape.isEmpty()){chosen.add(candidate);if(refuge==null||elapsed>=refugeUntil){refuge=escape.getLast();refugeUntil=elapsed+5;}}
        }return chosen;
    }
    public void deploySkulls(List<Boss.Cell> cells){for(var c:cells)if(skullsDeployed<3&&safePickupCell(c)&&walkable(c.row(),c.column())&&!c.equals(playerCell())&&!refuge(c.row(),c.column())&&upgrades.size()<12&&!upgrades.containsKey(c)){upgrades.put(c,Upgrade.SKULL);skullsDeployed++;}}
    boolean canDeploySkulls(){return skullsDeployed<3&&upgrades.size()<12;}
    boolean canSummon(){return totalSummons<BombermanBalance.SUMMON_BUDGET&&enemies.size()<BombermanBalance.MAX_SUMMONS;}
    public void summonGhosts(){
        if(totalSummons>=BombermanBalance.SUMMON_BUDGET)return;
        for(var c:interiorCells().stream().filter(c->enemyWalkable(c.row(),c.column(),null)&&GridNavigator.distance(c,playerCell())>=4&&danger().safe(c.row(),c.column(),0,1)).sorted(Comparator.comparingInt(c->-GridNavigator.distance(c,playerCell()))).toList()){
            if(enemies.size()>=BombermanBalance.MAX_SUMMONS||totalSummons>=BombermanBalance.SUMMON_BUDGET)break;
            enemies.add(new ArenaEnemy(ArenaEnemy.Type.FIRE_GHOST,c.row(),c.column(),true));totalSummons++;
            if(enemies.size()>=2)break;
        }
    }
    public DangerField danger(){if(danger==null||dangerClock<=0){danger=new DangerField(this);dangerClock=BombermanBalance.AI_INTERVAL;}return danger;}
    void invalidateDanger(){danger=null;}
    public Boss.Cell predictedPlayer(double seconds){
        if(history.size()<2)return playerCell();var oldest=history.getFirst();var newest=history.getLast();
        int deltaR=Integer.signum(newest.row()-oldest.row()),deltaC=Integer.signum(newest.column()-oldest.column());
        int n=Math.min(3,(int)(seconds/moveInterval()));var result=playerCell();
        for(int i=0;i<n;i++){var next=new Boss.Cell(result.row()+deltaR,result.column()+deltaC);if(!walkable(next.row(),next.column()))break;result=next;}
        return result;
    }
    public boolean camping(){return history.size()>=6&&history.stream().allMatch(c->GridNavigator.distance(c,playerCell())<=1);}
    @Override public void updateGame(double dt){
        if(!running||!Double.isFinite(dt)||dt<=0)return;
        double left=Math.min(dt,10);
        while(running&&left>1e-9){double step=Math.min(BombermanBalance.SIMULATION_STEP,left);left-=step;elapsed+=step;invulnerability=Math.max(0,invulnerability-step);dangerClock-=step;
            if(mode==Mode.TIME_ATTACK){timeRemaining=Math.max(0,timeRemaining-step);if(timeRemaining<=0){lives=0;running=false;break;}}
            if(skull!=null){skullRemaining=Math.max(0,skullRemaining-step);if(skullRemaining==0)skull=null;}
            forcedClock-=step;if(skull==Skull.FORCED_BOMBS&&forcedClock<=0){placeBomb();forcedClock=.65;}
            historyClock-=step;if(historyClock<=0){historyClock=.15;history.add(playerCell());while(history.size()>8)history.removeFirst();}
            blasts.removeIf(b->b.expires()<=elapsed);
            for(var h:List.copyOf(hazards))if(h.at()<=elapsed){emit(List.of(h.cell()),h.duration(),h.source(),h.kind());hazards.remove(h);}
            updateBombs(step);
            if(boss!=null){boss.update(step,this);damageBoss();if(boss.health()==0){enemies.clear();hazards.clear();for(Bomb b:List.copyOf(activeBombs))if(hostile(b)){activeBombs.remove(b);hostileBombs.remove(b);motions.remove(b);}}}
            for(var e:enemies)e.update(step,this);
            for(var e:List.copyOf(enemies))if(damaging(e.row,e.column,false)){enemies.remove(e);kills++;if(!e.summoned)score+=100;}
            double a=Math.min(1,step*24);drawRow+=(runner.getRow()-drawRow)*a;drawColumn+=(runner.getColumn()-drawColumn)*a;
            revealPendingPickups();checkDamage();checkExit();
        }
    }
    private boolean damaging(int r,int c,boolean player){return blasts.stream().anyMatch(b->b.row()==r&&b.column()==c&&(player||!b.hostile()));}
    private void damageBoss(){
        if(boss==null||boss.health()==0)return;
        for(var blast:blasts)if(!blast.hostile()&&boss.occupies(blast.row(),blast.column())&&boss.receiveExplosion(blast.source(),this)){
            score+=boss.health()==0?1000:200;kills++;break;
        }
    }
    private void checkDamage(){
        if(assistance.contains(Assistance.INVINCIBILITY)||invulnerability>0||lives==0)return;int r=runner.getRow(),c=runner.getColumn();
        if(damaging(r,c,true)||enemies.stream().anyMatch(e->e.row==r&&e.column==c)||(boss!=null&&boss.health()>0&&boss.contacts(r,c))){
            if(!assistance.contains(Assistance.UNLIMITED_LIVES))lives--;
            invulnerability=BombermanBalance.RESPAWN_IMMUNITY;var spawn=safeRespawn();runner.setRow(spawn.row());runner.setColumn(spawn.column());drawRow=spawn.row();drawColumn=spawn.column();if(lives==0)running=false;
        }
    }
    Boss.Cell safeRespawn(){
        return interiorCells().stream().filter(c->enemyWalkable(c.row(),c.column(),null)&&danger().safe(c.row(),c.column(),0,2.1)
            &&enemies.stream().allMatch(e->Math.abs(e.row-c.row())+Math.abs(e.column-c.column())>=2))
            .min(Comparator.comparingInt(c->GridNavigator.distance(c,new Boss.Cell(1,1)))).orElseGet(()->interiorCells().stream().filter(c->enemyWalkable(c.row(),c.column(),null)).max(Comparator.comparingDouble(c->danger().impact(c.row(),c.column()))).orElse(playerCell()));
    }
    private void checkExit(){
        if(!running||!exitOpen()||!blasts.isEmpty()||!playerCell().equals(ArenaMap.exit()))return;
        if(mode==Mode.TIME_ATTACK)score+=(int)timeRemaining*10;score+=500;running=false;victory=stage==totalStages();clear=!victory;
    }
}
