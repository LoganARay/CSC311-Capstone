package edu.farmingdale.csc311capstone.Breakout;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class BreakoutModesTest {
    @Test void exactlyFourPrimaryModes() { assertEquals(4,BreakoutGame.selectableModes().length); }
    @Test void onlyLastBallCostsLife() {
        var g=new BreakoutGame(BreakoutGame.Mode.MULTI_BALL); assertEquals(3,g.getBalls().size());
        g.getBalls().getFirst().setY(350); g.step(0.01,0); assertEquals(3,g.getLives()); assertEquals(2,g.getBalls().size());
        g.getBalls().forEach(b->b.setY(350)); assertTrue(g.step(0.01,0).ballLost()); assertEquals(2,g.getLives()); assertEquals(3,g.getBalls().size());
    }
    @Test void everyBallHasIndependentWallCollision() {
        var g=new BreakoutGame(BreakoutGame.Mode.MULTI_BALL);
        var first=g.getBalls().getFirst(); first.setX(549);
        var second=g.getBalls().get(1); second.setX(1);
        g.step(0.01,0); assertTrue(first.getVelocityX()<0); assertTrue(second.getVelocityX()>0);
    }
    @Test void timeAttackExpiresAndResets() {
        var g=new BreakoutGame(BreakoutGame.Mode.TIME_ATTACK); g.step(101,0); assertTrue(g.isExpired()); assertEquals(0,g.getTimeRemaining());
        g.resetGame(); assertFalse(g.isExpired()); assertEquals(100,g.getTimeRemaining());
    }
    @Test void timedWinAddsBonusOnceAndAllModesProgress() {
        for(var mode:BreakoutGame.selectableModes()) {
            var g=new BreakoutGame(mode); g.getBricks().stream().toList().forEach(g::removeBrick);
            int before=g.getScore(); g.awardTimeBonus(); int after=g.getScore(); g.awardTimeBonus(); assertEquals(after,g.getScore());
            assertEquals(mode==BreakoutGame.Mode.TIME_ATTACK?1000:0,after-before);
            assertTrue(g.advanceLevel()); assertEquals(2,g.getLevel());
            assertTrue(g.getBricks().stream().anyMatch(b->b.getHealth()>1));
        }
    }
    @Test void durableBrickNeedsMultipleContacts() {
        var brick=new Brick(10,10,20,10); brick.setDurability(3);
        assertFalse(brick.hit()); assertTrue(brick.isCracked()); assertFalse(brick.hit()); assertTrue(brick.hit());
    }
    @Test void normalAndTimedModesHaveNoDrops() {
        for(var mode:new BreakoutGame.Mode[]{BreakoutGame.Mode.NORMAL,BreakoutGame.Mode.TIME_ATTACK,BreakoutGame.Mode.MULTI_BALL}) {
            var g=new BreakoutGame(mode); g.getBricks().stream().toList().forEach(g::removeBrick); assertTrue(g.getDrops().isEmpty());
        }
    }
    @Test void multiballPickupUsesCurrentSlowSpeedAndCapsBallCount() {
        var g=new BreakoutGame(BreakoutGame.Mode.POWER_UP);
        g.getDrops().add(new BreakoutGame.Drop(BreakoutGame.PowerUp.SLOW,275,290)); g.updateDrops(0.01);
        double speed=Math.hypot(g.getBall().getVelocityX(),g.getBall().getVelocityY());
        for(int i=0;i<5;i++) { g.getDrops().add(new BreakoutGame.Drop(BreakoutGame.PowerUp.MULTIBALL,275,290)); g.updateDrops(0.01); }
        assertEquals(6,g.getBalls().size()); for(var ball:g.getBalls()) assertEquals(speed,Math.hypot(ball.getVelocityX(),ball.getVelocityY()),0.001);
        g.updateDrops(12); for(var ball:g.getBalls()) assertEquals(speed/0.74,Math.hypot(ball.getVelocityX(),ball.getVelocityY()),0.001);
    }
    @Test void simultaneousAdjacentBrickContactsDamageBothWithoutDoubleReversing() {
        var g=new BreakoutGame();g.getBricks().clear();
        g.getBricks().add(new Brick(100,60,30,18));g.getBricks().add(new Brick(130,60,30,18));
        g.getBall().setX(130);g.getBall().setY(110);g.getBall().bounceFromPaddle(0.05);
        g.step(0.2,0);assertTrue(g.getBricks().isEmpty());assertEquals(100,g.getScore());assertTrue(g.getBall().getVelocityY()>0);
    }


    @Test void activePowerUpsSurviveAnEndlessLevelTransition() {
        var game=new BreakoutGame(BreakoutGame.Mode.POWER_UP);
        for(var type:new BreakoutGame.PowerUp[]{BreakoutGame.PowerUp.WIDE,BreakoutGame.PowerUp.SLOW,BreakoutGame.PowerUp.MULTIBALL}) {
            game.getDrops().add(new BreakoutGame.Drop(type,275,290));game.updateDrops(.01);
        }
        double wide=game.getWideSeconds(),slow=game.getSlowSeconds();int balls=game.getBalls().size();
        game.getBricks().stream().toList().forEach(game::removeBrick);
        assertTrue(game.advanceLevel());assertEquals(2,game.getLevel());
        assertEquals(wide,game.getWideSeconds());assertEquals(slow,game.getSlowSeconds());
        assertEquals(150,game.getPaddle().getWidth());assertEquals(balls,game.getBalls().size());
        assertEquals(Math.hypot(180,180)*1.12*.74,Math.hypot(game.getBall().getVelocityX(),game.getBall().getVelocityY()),.001);
    }

    @org.junit.jupiter.api.io.TempDir java.nio.file.Path directory;
    @Test void controllerSavesAllModesWithCapturedOwnerAndRetry() throws Exception {
        var process=new ProcessBuilder(java.nio.file.Path.of(System.getProperty("java.home"),"bin","java").toString(),
                "--enable-native-access=ALL-UNNAMED","-Dcsc311.records.directory="+directory.resolve("records"),
                "-Duser.home="+directory,"-cp",System.getProperty("surefire.test.class.path",System.getProperty("java.class.path")),
                ResultProbe.class.getName()).redirectErrorStream(true).redirectOutput(directory.resolve("flow.log").toFile()).start();
        boolean done=process.waitFor(40,java.util.concurrent.TimeUnit.SECONDS);if(!done)process.destroyForcibly();
        assertTrue(done,"Breakout result probe timed out");
        assertEquals(0,process.exitValue(),()->{try{return java.nio.file.Files.readString(directory.resolve("flow.log"));}catch(Exception e){return e.toString();}});
        var restarted=new ProcessBuilder(java.nio.file.Path.of(System.getProperty("java.home"),"bin","java").toString(),
                "--enable-native-access=ALL-UNNAMED","-Dcsc311.records.directory="+directory.resolve("records"),
                "-Duser.home="+directory,"-cp",System.getProperty("surefire.test.class.path",System.getProperty("java.class.path")),
                ResultProbe.class.getName(),"--verify-saved").redirectErrorStream(true).redirectOutput(directory.resolve("restart.log").toFile()).start();
        boolean reopened=restarted.waitFor(20,java.util.concurrent.TimeUnit.SECONDS);if(!reopened)restarted.destroyForcibly();
        assertTrue(reopened,"Breakout restart timed out");
        assertEquals(0,restarted.exitValue(),()->{try{return java.nio.file.Files.readString(directory.resolve("restart.log"));}catch(Exception e){return e.toString();}});
    }
    public static class ResultProbe {
        public static void main(String[] args){javafx.application.Application.launch(ResultApp.class,args);}
    }
    public static class ResultApp extends javafx.application.Application {
        private javafx.stage.Stage stage;
        private BreakoutController controller;
        private final edu.farmingdale.csc311capstone.GameResult.Player owner=new edu.farmingdale.csc311capstone.GameResult.Player(
                edu.farmingdale.csc311capstone.GameResult.Identity.VERIFIED,"fixture-a","alpha");
        private Object field(Object target,String name)throws Exception {
            Class<?> type=target instanceof Class<?> c?c:target.getClass();
            var field=type.getDeclaredField(name);field.setAccessible(true);return field.get(target instanceof Class<?>?null:target);
        }
        private void set(Object target,String name,Object value)throws Exception {var field=target.getClass().getDeclaredField(name);field.setAccessible(true);field.set(target,value);}
        private void tick()throws Exception {var m=BreakoutController.class.getDeclaredMethod("updateMovement",double.class);m.setAccessible(true);m.invoke(controller,.01);}
        private void check(boolean value,String message){if(!value)throw new AssertionError(message);}
        private void click(String id){stage.getScene().getRoot().applyCss();((javafx.scene.control.Button)stage.getScene().lookup("#"+id)).fire();}
        private void key(javafx.scene.input.KeyCode code) {
            var root=stage.getScene().getRoot();
            root.fireEvent(new javafx.scene.input.KeyEvent(javafx.scene.input.KeyEvent.KEY_PRESSED,"","",code,false,false,false,false));
            root.fireEvent(new javafx.scene.input.KeyEvent(javafx.scene.input.KeyEvent.KEY_RELEASED,"","",code,false,false,false,false));
        }
        private void startMode(BreakoutGame.Mode mode)throws Exception {
            edu.farmingdale.csc311capstone.ArcadeRecords.usePlayer(owner);
            var loader=new javafx.fxml.FXMLLoader(getClass().getResource("/edu/farmingdale/csc311capstone/breakout-view.fxml"));
            javafx.scene.Parent root=loader.load();controller=loader.getController();stage.setScene(new javafx.scene.Scene(root));stage.show();
            check(stage.getScene().lookup("#breakout-play")!=null,"Main menu missing");click("breakout-play");root.applyCss();
            @SuppressWarnings("unchecked") var choices=(javafx.scene.control.ChoiceBox<BreakoutGame.Mode>)root.lookup(".choice-box");
            choices.setValue(mode);click("breakout-start");((javafx.animation.AnimationTimer)field(controller,"gameLoop")).stop();
            check(field(controller,"screen").toString().equals("PLAYING"),"Mode did not start");
            BreakoutGame original=game();
            var positions=original.getBalls().stream().map(b->java.util.List.of(b.getX(),b.getY())).toList();
            double elapsed=original.getElapsedTime(),remaining=original.getTimeRemaining();
            key(javafx.scene.input.KeyCode.ESCAPE);
            check(field(controller,"screen").toString().equals("PAUSED"),"ESC pause missing");
            var loop=(javafx.animation.AnimationTimer)field(controller,"gameLoop");
            for(int n=0;n<100;n++)loop.handle(1_000_000_000L+n*20_000_000L);
            check(positions.equals(original.getBalls().stream().map(b->java.util.List.of(b.getX(),b.getY())).toList())
                    && original.getElapsedTime()==elapsed && original.getTimeRemaining()==remaining,"Paused gameplay advanced");
            key(javafx.scene.input.KeyCode.ESCAPE);
            check(game()==original && field(controller,"screen").toString().equals("PLAYING"),"Resume reset the run");
            key(javafx.scene.input.KeyCode.ESCAPE);click("breakout-restart");
            check(game()!=original && game().getMode()==mode && game().getLevel()==1 && game().getLives()==3,"Restart changed mode or failed to reset");
            key(javafx.scene.input.KeyCode.ESCAPE);click("breakout-pause-main-menu");
            check(field(controller,"screen").toString().equals("MAIN_MENU"),"Pause menu left Breakout instead of opening its menu");
            click("breakout-play");click("breakout-start");
            ((javafx.animation.AnimationTimer)field(controller,"gameLoop")).stop();
            edu.farmingdale.csc311capstone.ArcadeRecords.usePlayer(new edu.farmingdale.csc311capstone.GameResult.Player(
                    edu.farmingdale.csc311capstone.GameResult.Identity.VERIFIED,"fixture-b","beta"));
        }
        private BreakoutGame game()throws Exception{return (BreakoutGame)field(controller,"game");}
        private void endRun()throws Exception {
            if(game().getMode()==BreakoutGame.Mode.TIME_ATTACK)set(game(),"timeRemaining",0.0);
            else {while(game().getLives()>1)game().loseLife();game().getBalls().forEach(b->b.setY(350));}
            tick();check(field(controller,"screen").toString().equals("GAME_OVER"),"Missing game over");
        }
        public void start(javafx.stage.Stage stage){this.stage=stage;try {
            if(getParameters().getRaw().contains("--verify-saved")) {
                var loader=new javafx.fxml.FXMLLoader(getClass().getResource("/edu/farmingdale/csc311capstone/breakout-view.fxml"));
                javafx.scene.Parent root=loader.load();stage.setScene(new javafx.scene.Scene(root));stage.show();
                var saved=edu.farmingdale.csc311capstone.ArcadeRecords.results(owner).get(5,java.util.concurrent.TimeUnit.SECONDS);
                check(saved.size()==5,"Saved Breakout runs missing after application restart");
                for(var mode:BreakoutGame.selectableModes())check(saved.stream().anyMatch(r->r.mode().equals(mode.name())),"Mode missing after restart");
                check(saved.stream().allMatch(r->!r.eligibleCompletionTime()),"Losing run became completion record after restart");
                check(saved.stream().filter(r->r.highestLevel()==5 && r.completedLevels()==4).count()==4,"Progression missing after restart");
                finish(0);return;
            }
            for(var mode:BreakoutGame.selectableModes()) {
                startMode(mode);
                for(int level=1;level<=4;level++){game().getBricks().stream().toList().forEach(game()::removeBrick);tick();}
                check(game().getLevel()==5,"Endless layouts stopped");endRun();
                var id=(java.util.UUID)field(controller,"runId");
                var result=edu.farmingdale.csc311capstone.ArcadeRecords.results(owner).get(5,java.util.concurrent.TimeUnit.SECONDS)
                        .stream().filter(r->r.runId().equals(id)).findFirst().orElseThrow();
                check(result.player().equals(owner),"Run moved to the newly selected player");
                check(result.mode().equals(mode.name()) && result.highestLevel()==5 && result.completedLevels()==4,"Wrong progression/mode");
                check(result.outcome()==(mode==BreakoutGame.Mode.TIME_ATTACK?edu.farmingdale.csc311capstone.GameResult.Outcome.TIMEOUT:
                        edu.farmingdale.csc311capstone.GameResult.Outcome.DEFEAT),"Wrong outcome");
                check(!result.eligibleCompletionTime(),"Endless run became best completion time");
                check(result.finalScore()==game().getScore(),"Wrong score");
                edu.farmingdale.csc311capstone.ArcadeRecords.save(result).get(5,java.util.concurrent.TimeUnit.SECONDS);
            }
            var original=(edu.farmingdale.csc311capstone.ArcadeRecords.ResultStore)field(edu.farmingdale.csc311capstone.ArcadeRecords.class,"store");
            edu.farmingdale.csc311capstone.ArcadeRecords.useStore(new edu.farmingdale.csc311capstone.ArcadeRecords.ResultStore(){
                public void save(edu.farmingdale.csc311capstone.GameResult result)throws java.io.IOException{throw new java.io.IOException("Fixture failure");}
                public java.util.List<edu.farmingdale.csc311capstone.GameResult> load(){return java.util.List.of();}
            }).get(5,java.util.concurrent.TimeUnit.SECONDS);
            startMode(BreakoutGame.Mode.NORMAL);endRun();
            edu.farmingdale.csc311capstone.ArcadeRecords.results(owner).get(5,java.util.concurrent.TimeUnit.SECONDS);
            javafx.application.Platform.runLater(()->{try{
                var retry=(javafx.scene.control.Button)stage.getScene().lookup("#breakout-retry-save");
                check(retry.isVisible(),"Failed save offered no retry");
                edu.farmingdale.csc311capstone.ArcadeRecords.useStore(original).get(5,java.util.concurrent.TimeUnit.SECONDS);
                retry.fire();
                var saved=edu.farmingdale.csc311capstone.ArcadeRecords.results(owner).get(5,java.util.concurrent.TimeUnit.SECONDS);
                check(saved.size()==5,"Retry lost or duplicated runs");
                javafx.application.Platform.runLater(()->{try{check(!retry.isVisible(),"Successful retry not acknowledged");finish(0);}catch(Throwable e){e.printStackTrace();finish(1);}});
            }catch(Throwable e){e.printStackTrace();finish(1);}});
        }catch(Throwable e){e.printStackTrace();finish(1);}}
        private void finish(int code){stage.close();javafx.application.Platform.exit();System.exit(code);}
    }
}
