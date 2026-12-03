package edu.farmingdale.csc311capstone.Bomberman;

import javafx.scene.image.*;
import javafx.scene.paint.Color;
import javafx.scene.input.KeyCode;
import java.util.Objects;

final class CampaignArt {
    private static final Image[] BOSSES = bossFrames();
    private static final Image[] ENEMIES = {load("enemies/balloon"),load("enemies/beetle"),load("enemies/fire_ghost_fuller")};
    private static final Image[][] PLAYER = playerFrames();
    private static final Image[][] ENEMY_FRAMES = enemyFrames();
    private static final Image[][] TILES = new Image[3][3];
    private static final Image[] EXTERIORS = new Image[3];
    private static final Image[] ICONS = new Image[CampaignGame.Upgrade.values().length];
    static {
        String[] worlds={"meadow","ember","frost"};
        String[] kinds={"floor","pillar","crate"};
        for(int world=0;world<3;world++){
            for(int kind=0;kind<3;kind++)TILES[world][kind]=arenaTile(worlds[world],kinds[kind]);
            EXTERIORS[world]=arenaTile(worlds[world],"exterior");
        }
        String[] colors={"#e7b958","#f48a50","#ef695f","#68d6a3","#67bce8","#b3a2f4","#e6e2c5"};
        String[][] glyphs={
            {"   #   ","  #    ","  ###  "," ##### "," ##### "," ##### ","  ###  "},
            {"   #   "," # # # ","  ###  ","#######","  ###  "," # # # ","   #   "},
            {"#  #  #"," # # # ","  ###  ","#######","  ###  "," # # # ","#  #  #"},
            {"   ##  ","  ##   "," ##### ","   ##  ","  ##   "," ##    ","##     "},
            {" #   # ","  # #  ","   #   "," ##### "," # # # "," ##### ","       "},
            {"  ##   ","  ##   ","  ###  "," ####  "," ######"," #    #"," ######"},
            {" ##### ","#######","# # # #","#######"," ##### "," # # # ","  ###  "}
        };
        for(int n=0;n<ICONS.length;n++) {
            WritableImage image=new WritableImage(32,32);
            for(int y=3;y<29;y++)for(int x=3;x<29;x++)image.getPixelWriter().setColor(x,y,x<5||y<5||x>26||y>26?Color.web("#172337"):Color.web(colors[n]));
            for(int y=0;y<7;y++)for(int x=0;x<7;x++)if(glyphs[n][y].charAt(x)=='#')
                for(int dy=0;dy<2;dy++)for(int dx=0;dx<2;dx++)image.getPixelWriter().setColor(9+x*2+dx,9+y*2+dy,Color.web("#172337"));
            ICONS[n]=image;
        }
    }
    private CampaignArt() {}
    private static Image load(String path) {
        String resource = "/edu/farmingdale/csc311capstone/BombermanArt/" + path + ".png";
        var stream = Objects.requireNonNull(CampaignArt.class.getResourceAsStream(resource),
                "Missing Bomberman artwork: " + resource);
        return new Image(stream);
    }
    private static Image arenaTile(String world,String kind){
        Image tile=load("arenas/"+world+"/"+kind);
        if(tile.getWidth()!=ArenaMap.TILE||tile.getHeight()!=ArenaMap.TILE)throw new IllegalArgumentException("Arena tiles must be 32x32: "+world+"/"+kind);
        return tile;
    }
    static Image tile(int world,int kind) { return TILES[world][kind]; }
    static Image tile(int world,int kind,int row,int column){
        boolean exterior=row==0||column==0||row==ArenaMap.ROWS-1||column==ArenaMap.COLUMNS-1;
        return kind==GameMap.WALL&&exterior?EXTERIORS[world]:TILES[world][kind];
    }
    static Image boss(int world) { return BOSSES[world]; }
    static Image upgrade(CampaignGame.Upgrade type) { return ICONS[type.ordinal()]; }
    static Image enemy(ArenaEnemy.Type type,double time) { return ENEMY_FRAMES[type.ordinal()][(int)(time*5)%2]; }
    private static Image[] bossFrames() {
        String[] names = {"dreadclaw", "doom_balloon", "phantom_king"};
        int[] sizes = {64,64,80};
        Image[] frames = new Image[names.length];
        for (int i = 0; i < names.length; i++) {
            Image source = load("bosses/retro/" + names[i]);
            frames[i] = bossPalette(normalize(source, 0, (int) source.getWidth(), sizes[i], 0),i);
        }
        return frames;
    }

    private static Image bossPalette(Image sprite,int world){
        String[][] colors={
            {"080810","111038","080c69","090a9f","1018d0","2026ff","560c1c","89121a","bd1815","ed2d19","ff6232","ff9664","8a4d08","c58108","f5c400","ffe334","424455","747580","a2a4ac","d4d5da","fffaf1"},
            {"0b0913","211626","49334f","75667e","bdbac7","fff3de","45155d","7b229e","af43c5","58151d","9f281a","d4490e","f77b09","ffab21","ffe05c","63401b","aa7027","e7a638","a23325","eb4d31","f49a66"},
            {"0c0816","20102f","382047","573068","78438b","a16ab7","d0a0d9","43132d","761c3c","ac2850","da4561","912b12","ce4814","f5751b","ffa537","ffd862","8e560e","c78c17","ffe139","a91829","f64c4e","fff0ba"}
        };
        int[] palette=java.util.Arrays.stream(colors[world]).mapToInt(c->0xff000000|Integer.parseInt(c,16)).toArray();
        int size=(int)sprite.getWidth();WritableImage result=new WritableImage(size,size);
        for(int y=0;y<size;y++)for(int x=0;x<size;x++){
            int pixel=sprite.getPixelReader().getArgb(x,y);if((pixel>>>24)<128)continue;
            int best=palette[0],distance=Integer.MAX_VALUE;
            for(int color:palette){
                int red=(pixel>>16&255)-(color>>16&255),green=(pixel>>8&255)-(color>>8&255),blue=(pixel&255)-(color&255);
                int difference=red*red+green*green+blue*blue;
                if(difference<distance){distance=difference;best=color;}
            }
            result.getPixelWriter().setArgb(x,y,best);
        }
        return result;
    }

    private static Image[][] enemyFrames() {
        Image[][] frames = new Image[3][2];
        for(int n=0;n<3;n++) {
            frames[n][0]=normalize(ENEMIES[n],0,(int)ENEMIES[n].getWidth(),32,0);
            frames[n][1]=normalize(ENEMIES[n],0,(int)ENEMIES[n].getWidth(),32,1);
        }
        return frames;
    }
    private static Image[][] playerFrames() {
        Image[][] frames=new Image[9][2];
        for(int n=0;n<9;n++) {
            Image original=load(String.format("player/red_black_%02d",n+1));
            if(original.getWidth()!=32||original.getHeight()!=48)throw new IllegalArgumentException("Player frames must be 32x48");
            // The supplied frames face left; column 1 is their right-facing mirror.
            frames[n][0]=original;WritableImage flipped=new WritableImage(32,48);
            for(int y=0;y<48;y++)for(int x=0;x<32;x++)flipped.getPixelWriter().setArgb(x,y,original.getPixelReader().getArgb(31-x,y));
            frames[n][1]=flipped;
        }
        return frames;
    }
    static int playerFrameIndex(double time,boolean walking){return walking?3+(int)(time*9)%6:(int)(time*4)%3;}
    private static Image normalize(Image source,int left,int width,int size,int bob) {
        PixelReader pixels=source.getPixelReader();
        int minX=left+width, minY=(int)source.getHeight(), maxX=left, maxY=0;
        for(int y=0;y<(int)source.getHeight();y++) for(int x=left;x<left+width;x++) {
            if((pixels.getArgb(x,y)>>>24)>100) { minX=Math.min(minX,x); maxX=Math.max(maxX,x); minY=Math.min(minY,y); maxY=Math.max(maxY,y); }
        }
        WritableImage result=new WritableImage(size,size);
        if(minX>maxX||minY>maxY) throw new IllegalArgumentException("Empty sprite frame");
        double scale=Math.min((size-4.0)/(maxX-minX+1),(size-4.0)/(maxY-minY+1));
        int w=Math.max(1,(int)((maxX-minX+1)*scale)), h=Math.max(1,(int)((maxY-minY+1)*scale));
        int offsetX=(size-w)/2, offsetY=size-h-2-bob;
        for(int y=0;y<h;y++) for(int x=0;x<w;x++)
            result.getPixelWriter().setArgb(offsetX+x,offsetY+y,pixels.getArgb(Math.min(maxX,minX+(int)(x/scale)),Math.min(maxY,minY+(int)(y/scale))));
        return result;
    }
    static Image player(KeyCode facing,double time,boolean walking,boolean defeat,boolean victory,boolean hurt) {
        int frame=defeat?0:playerFrameIndex(time,walking&&!victory);
        return PLAYER[frame][facing==KeyCode.LEFT?0:1];
    }
}
