package edu.farmingdale.csc311capstone.Bomberman;

import javafx.scene.image.*;
import java.util.Objects;

/** Loads supplied transparent artwork and fits pixels to a native sprite frame. */
final class SpriteArtwork {
    private SpriteArtwork() {}
    static Image load(String path) {
        String resource = "/edu/farmingdale/csc311capstone/BombermanArt/" + path + ".png";
        var stream = Objects.requireNonNull(SpriteArtwork.class.getResourceAsStream(resource),
                "Missing Bomberman artwork: " + resource);
        return new Image(stream);
    }
    static Image normalize(Image source,int left,int width,int size,int bob) {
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
}
