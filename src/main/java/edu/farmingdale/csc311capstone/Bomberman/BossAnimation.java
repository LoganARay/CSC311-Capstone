package edu.farmingdale.csc311capstone.Bomberman;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.Image;
import javafx.scene.image.WritableImage;
import java.util.HashMap;
import java.util.Map;

/** Discrete pixel poses assembled from the approved sprites; logical collision footprints never change. */
final class BossAnimation {
    private enum Pose { IDLE, WALK, PREPARE, ATTACK, CAST, TELEPORT, TRANSFORM, HURT, DEFEAT }
    private static final Map<Integer,Image> FRAMES=new HashMap<>();
    private BossAnimation() {}

    static void draw(GraphicsContext g,Boss boss,int world,double time){
        Pose pose=switch(boss.state()){
            case TELEGRAPHING->boss.attack()==Boss.Attack.TELEPORT?Pose.TELEPORT:Pose.PREPARE;
            case ATTACKING->boss.attack()==Boss.Attack.TELEPORT?Pose.TELEPORT:
                    world==2?Pose.CAST:Pose.ATTACK;
            case MOVING,DISENGAGING->Pose.WALK;
            case HURT->Pose.HURT;
            case TRANSFORMING,PHASE_TRANSITION->Pose.TRANSFORM;
            case DEFEATED->Pose.DEFEAT;
            default->Pose.IDLE;
        };
        double progress=boss.stateProgress();
        int frame=(pose==Pose.IDLE||pose==Pose.WALK)?(int)(time*(pose==Pose.WALK?9:4))%8:
                Math.min(7,(int)(progress*8));
        int key=world*1000+pose.ordinal()*8+frame;
        Image image=FRAMES.computeIfAbsent(key,k->frame(CampaignArt.boss(world),world,pose,frame));
        double x=boss.drawColumn()*ArenaMap.TILE,y=boss.drawRow()*ArenaMap.TILE;
        int bob=world==0?0:new int[]{0,-1,-2,-2,-1,0,1,1}[(int)(time*6)%8];
        if(boss.attack()==Boss.Attack.DIVE&&boss.state()==Boss.State.TELEGRAPHING)bob-=frame;
        if(boss.attack()==Boss.Attack.DIVE&&boss.state()==Boss.State.ATTACKING)bob-=(7-frame)*2;
        if(pose==Pose.HURT){x+=frame%2==0?-1:1;g.setGlobalAlpha(frame%2==0?.5:1);}
        if(pose==Pose.TELEPORT){
            double visible=boss.state()==Boss.State.TELEGRAPHING?1-Math.max(0,(progress-.5)*2):Math.min(1,progress*3);
            g.setGlobalAlpha(visible);
        }
        if(pose==Pose.DEFEAT){
            if(world==1)y+=frame*2;
            g.setGlobalAlpha(boss.defeatOpacity());
        }
        double size=boss.size*ArenaMap.TILE;
        g.drawImage(image,Math.rint(x),Math.rint(y)+bob,size,size);
        g.setGlobalAlpha(1);
    }

    private static Image frame(Image original,int world,Pose pose,int frame){
        int size=(int)original.getWidth();
        WritableImage result=new WritableImage(size,size);
        var source=original.getPixelReader();var pixels=result.getPixelWriter();
        int wave=new int[]{0,1,2,1,0,-1,-2,-1}[frame];
        boolean preparing=pose==Pose.PREPARE||pose==Pose.TRANSFORM;
        boolean striking=pose==Pose.ATTACK||pose==Pose.CAST;
        for(int y=0;y<size;y++)for(int x=0;x<size;x++){
            int argb=source.getArgb(x,y);if((argb>>>24)==0)continue;
            double u=(double)x/size,v=(double)y/size;
            int dx=0,dy=0;
            if(world==0){
                boolean side=u<.28||u>.72;
                if(side&&v<.65)dy=preparing?-(frame/2):striking?3-frame/2:wave/2;
                if(side&&v>.64){dx=pose==Pose.WALK?(u<.5?wave:-wave):wave/2;dy=(y/7+frame)%2;}
                if(striking&&v<.3)dy=2;
            }else if(world==1){
                if(v>.78)dx=wave;
                else if(pose==Pose.WALK)dx=(int)Math.round((v-.5)*wave);
                if(striking&&v>.3&&v<.57)dy=frame%4<2?-1:1;
                if(preparing&&v<.78)dy=-frame/4;
                if(pose==Pose.DEFEAT){dy=(int)((size-y)*frame/18.0);dx=(int)((size/2.0-x)*frame/35.0);}
            }else{
                if(v>.65)dx=((y/6+frame)%4<2?1:-1)*Math.max(1,Math.abs(wave));
                if((u<.3||u>.7)&&v>.35&&v<.7)dy=preparing?-frame/2:striking?-3+frame/3:wave/2;
                if(pose==Pose.TRANSFORM&&v>.5)dx+=u<.5?-frame/3:frame/3;
            }
            if(pose==Pose.DEFEAT){
                if(world==2&&((x*13+y*7)%8)<frame)continue;
                if(world==0){dy+=frame/2+(x/8%2)*frame/3;if(y<size*frame/10)continue;}
            }
            int tx=x+dx,ty=y+dy;
            if(tx>=0&&ty>=0&&tx<size&&ty<size)pixels.setArgb(tx,ty,argb);
        }
        return result;
    }
}
