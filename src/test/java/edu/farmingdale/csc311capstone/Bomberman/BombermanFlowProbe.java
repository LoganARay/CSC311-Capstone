package edu.farmingdale.csc311capstone.Bomberman;

import edu.farmingdale.csc311capstone.*;
import javafx.application.*;
import javafx.animation.*;
import javafx.fxml.*;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.scene.input.*;
import javafx.stage.Stage;
import javafx.util.Duration;
import java.lang.reflect.*;
import java.util.*;

public final class BombermanFlowProbe {
    public static void main(String[] args){Application.launch(App.class,args);}
    public static final class App extends Application {
        private Stage stage; private BombermanController controller; private int checks;
        private Object field(Object target,String name) throws Exception {Field f=target.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(target);}
        private void set(Object target,String name,Object value)throws Exception{Field f=target.getClass().getDeclaredField(name);f.setAccessible(true);f.set(target,value);}
        private void invoke(String name)throws Exception{Method m=BombermanController.class.getDeclaredMethod(name);m.setAccessible(true);m.invoke(controller);}
        private CampaignGame game()throws Exception{return (CampaignGame)field(controller,"game");}
        private String screen()throws Exception{return field(controller,"screen").toString();}
        private void tick(double dt)throws Exception{Method m=BombermanController.class.getDeclaredMethod("tick",double.class);m.setAccessible(true);m.invoke(controller,dt);}
        private void check(boolean condition,String message){if(!condition)throw new AssertionError(message);checks++;}
        private void click(String id){Node n=stage.getScene().lookup("#"+id);if(!(n instanceof Button b))throw new AssertionError("Missing "+id);b.fire();}
        private void key(KeyCode code){Parent root=stage.getScene().getRoot();root.fireEvent(new KeyEvent(KeyEvent.KEY_PRESSED,"","",code,false,false,false,false));root.fireEvent(new KeyEvent(KeyEvent.KEY_RELEASED,"","",code,false,false,false,false));}
        private void saved(GameResult.Outcome expected)throws Exception {
            var id=(java.util.UUID)field(controller,"runId");
            var owner=(GameResult.Player)field(controller,"runPlayer");
            var results=ArcadeRecords.results(owner).get(5,java.util.concurrent.TimeUnit.SECONDS);
            var result=results.stream().filter(r->r.runId().equals(id)).findFirst().orElseThrow();
            check(result.outcome()==expected && result.mode().equals(game().mode().name()),"Wrong saved result/mode");
            check(result.highestLevel()==game().getLevel(),"Highest level not saved");
            check(result.completedLevels()==(expected==GameResult.Outcome.VICTORY?game().totalStages():game().getLevel()-1),"Wrong completed levels");
            check(result.finalScore()==game().getScore(),"Final score not saved");
            check(expected==GameResult.Outcome.VICTORY || !result.eligibleCompletionTime(),"Failure qualified as completion time");
            ArcadeRecords.save(result).get(5,java.util.concurrent.TimeUnit.SECONDS);
            check(ArcadeRecords.results(owner).get(5,java.util.concurrent.TimeUnit.SECONDS).stream().filter(r->r.runId().equals(id)).count()==1,"Duplicate run saved");
        }
        private void freezeCheck()throws Exception{
            var g=game();double elapsed=g.elapsed(),remaining=g.remaining(),curse=g.skullRemaining();
            double animation=(double)field(controller,"animationTime");var pos=g.playerCell();
            var bombs=g.getBombs().stream().map(b->b.getSecondsRemaining()).toList();
            var enemies=g.enemies().stream().map(e->List.of(e.drawRow,e.drawColumn)).toList();
            var blasts=List.copyOf(g.blasts());var hazards=List.copyOf(g.hazards());
            var boss=g.boss();Object state=boss==null?null:List.of(boss.state(),boss.drawRow(),boss.drawColumn(),boss.health());
            key(KeyCode.RIGHT);key(KeyCode.SPACE);key(KeyCode.R);key(KeyCode.F);key(KeyCode.X);
            for(int i=0;i<100;i++)tick(.05);
            check(g==game() && elapsed==g.elapsed() && remaining==g.remaining() && curse==g.skullRemaining(),"Paused clocks/session changed");
            check(pos.equals(g.playerCell()) && bombs.equals(g.getBombs().stream().map(b->b.getSecondsRemaining()).toList()),"Paused player/bombs changed");
            check(enemies.equals(g.enemies().stream().map(e->List.of(e.drawRow,e.drawColumn)).toList()) && blasts.equals(g.blasts()) && hazards.equals(g.hazards()),"Paused enemies/explosions/hazards changed");
            check(Objects.equals(state,boss==null?null:List.of(boss.state(),boss.drawRow(),boss.drawColumn(),boss.health())),"Paused boss changed");
            check(animation==(double)field(controller,"animationTime"),"Paused animation changed");
        }
        @SuppressWarnings("unchecked") private void complete()throws Exception{
            var g=game();((List<?>)field(g,"enemies")).clear();((List<?>)field(g,"blasts")).clear();
            if(g.boss()!=null){Field f=Boss.class.getDeclaredField("health");f.setAccessible(true);f.setInt(g.boss(),0);}
            var exit=ArenaMap.exit();g.getPlayer().setRow(exit.row());g.getPlayer().setColumn(exit.column());
            Method checkExit=CampaignGame.class.getDeclaredMethod("checkExit");checkExit.setAccessible(true);checkExit.invoke(g);
            tick(.001);
        }
        public void start(Stage stage){this.stage=stage;try{
            var loader=new FXMLLoader(getClass().getResource("/edu/farmingdale/csc311capstone/bomberman-view.fxml"));
            Parent root=loader.load();controller=loader.getController();stage.setScene(new Scene(root));stage.show();
            ((AnimationTimer)field(controller,"gameLoop")).stop();
            if(getParameters().getRaw().contains("--verify-saved")) {
                var runs=ArcadeRecords.results(GameResult.Player.guest()).get(5,java.util.concurrent.TimeUnit.SECONDS);
                check(runs.size()==7,"Saved Bomberman runs missing after application restart");
                check(runs.stream().filter(r->r.outcome()==GameResult.Outcome.VICTORY).count()==3,"Victories missing after restart");
                check(runs.stream().filter(r->r.outcome()==GameResult.Outcome.DEFEAT).count()==3,"Defeats missing after restart");
                check(runs.stream().filter(r->r.outcome()==GameResult.Outcome.TIMEOUT).count()==1,"Timeout missing after restart");
                check(runs.stream().anyMatch(r->r.mode().equals("STORY") && r.outcome()==GameResult.Outcome.DEFEAT
                        && r.highestLevel()==2 && r.completedLevels()==1),"Partial progression missing after restart");
                System.out.println("BOMBERMAN RESTART VERIFIED");finish(0);return;
            }
            check(screen().equals("MENU"),"Dedicated menu missing");
            check(root.lookup("#modeSelector")==null && root.lookup("#statusLabel")==null,"Old UI remains");
            click("mainOptions");check(screen().equals("OPTIONS"),"Main options failed");click("optionsBack");
            String[] modes={"storyMode","timeAttack","bossRush"};
            for(String mode:modes){
                click(mode);((AnimationTimer)field(controller,"gameLoop")).stop();
                check(game().isRunning() && screen().equals("PLAYING"),"Mode not immediate: "+mode);
                game().collect(CampaignGame.Upgrade.EXTRA_BOMB);game().collect(CampaignGame.Upgrade.REMOTE_CONTROL);
                key(KeyCode.SPACE);check(!game().getBombs().isEmpty(),"Space binding broken");game().collect(CampaignGame.Upgrade.SKULL);
                key(KeyCode.ESCAPE);check(game().isPaused(),"ESC did not pause");freezeCheck();
                var same=game();click("pauseOptions");check(screen().equals("OPTIONS"),"Pause options failed");freezeCheck();
                ((Slider)root.lookup("#musicVolume")).setValue(.1);((CheckBox)root.lookup("#musicToggle")).fire();
                ((Slider)root.lookup("#effectsVolume")).setValue(0);((CheckBox)root.lookup("#effectsToggle")).fire();
                click("optionsBack");check(screen().equals("PAUSED") && game()==same && !game().isRunning(),"Options resumed/reset game");
                click("exitRun");check(screen().equals("CONFIRM"),"No exit confirmation");click("cancelExit");freezeCheck();
                click("pauseClose");check(game()==same && game().isRunning(),"X reset or failed resume");
                key(KeyCode.P);check(game().isPaused(),"Existing P shortcut lost");key(KeyCode.ESCAPE);check(game().isRunning(),"ESC resume failed");
                // Restart the same mode via confirmed menu exit, then traverse its real portal completion state.
                key(KeyCode.ESCAPE);click("exitRun");click("confirmExit");check(screen().equals("MENU"),"Exit trapped mode");click(mode);
                ((AnimationTimer)field(controller,"gameLoop")).stop();
                for(int stageNumber=1;stageNumber<=game().totalStages();stageNumber++){
                    var g=game();g.collect(CampaignGame.Upgrade.EXTRA_BOMB);int capacity=g.capacity(),lives=g.lives();
                    int score=g.getScore();complete();check(g.getScore()>score,"Clear score missing");
                    if(stageNumber==g.totalStages()) {check(screen().equals("VICTORY"),"Final stage not victory");break;}
                    check(screen().equals("COMPLETE") && !g.isRunning(),"Missing completion interlude");
                    key(KeyCode.ESCAPE);click("pauseOptions");freezeCheck();click("optionsBack");key(KeyCode.ESCAPE);
                    tick(1.99);check(g.getLevel()==stageNumber,"Advanced too early");tick(.02);
                    check(g==game() && g.getLevel()==stageNumber+1 && g.isRunning(),"Auto next failed or reset run");
                    check(g.capacity()==capacity && g.lives()==lives && g.getScore()>score,"Carryover lost");
                    tick(.01);check(g.getLevel()==stageNumber+1,"Duplicate transition");
                }
                saved(GameResult.Outcome.VICTORY);
                click("playAgain");check(game().getLevel()==1 && game().isRunning(),"Replay failed");
                if(mode.equals("storyMode")) { complete();tick(2.1); }
                set(game(),"lives",0);set(game(),"running",false);tick(.01);check(screen().equals("GAME_OVER"),"Game Over missing");
                saved(GameResult.Outcome.DEFEAT);
                click("playAgain");check(game().lives()==3 && game().isRunning(),"Try Again failed");
                if(mode.equals("timeAttack")) {
                    set(game(),"timeRemaining",0.0);tick(.01);saved(GameResult.Outcome.TIMEOUT);
                    click("playAgain");
                }
                key(KeyCode.ESCAPE);click("exitRun");click("confirmExit");
            }
            // Verify actual wall-clock progression uses the one AnimationTimer, without manual ticks.
            click("timeAttack");complete();
            PauseTransition wait=new PauseTransition(Duration.seconds(3));wait.setOnFinished(e->{try{
                check(game().getLevel()==2 && screen().equals("PLAYING"),"Real two-second transition failed");
                key(KeyCode.ESCAPE);click("exitRun");click("confirmExit");click("backToArcade");
                check(!stage.getScene().getRoot().getStyleClass().contains("bomberman-ui"),"Back to arcade failed");
                check((boolean)field(controller,"disposed"),"Old controller not disposed");
                double elapsed=game().elapsed();tick(10);check(game().elapsed()==elapsed,"Detached loop still runs");
                System.out.println("BOMBERMAN FLOW PASSED: "+checks+" checks; all modes, all stages, pause/options/freeze, terminal screens, real timer and arcade exit");finish(0);
            }catch(Throwable error){error.printStackTrace();finish(1);}});wait.play();
        }catch(Throwable error){error.printStackTrace();finish(1);}}
        private void finish(int code){stage.close();Platform.exit();System.exit(code);}
    }
}
