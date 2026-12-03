package edu.farmingdale.csc311capstone;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.TimeUnit;
import static org.junit.jupiter.api.Assertions.*;

class ArcadeRecordsTest {
    @TempDir Path directory;

    private Process child(String operation, Path records) throws Exception {
        return new ProcessBuilder(Path.of(System.getProperty("java.home"),"bin","java").toString(),
                "-Dcsc311.records.directory="+records, "-Duser.home="+directory,
                "-cp",System.getProperty("surefire.test.class.path",System.getProperty("java.class.path")),
                Probe.class.getName(),operation).redirectErrorStream(true).start();
    }
    private void run(String operation, Path records) throws Exception {
        Process process=child(operation,records);
        boolean done=process.waitFor(20,TimeUnit.SECONDS); if(!done)process.destroyForcibly();
        assertTrue(done,"Records child timed out");
        assertEquals(0,process.exitValue(),()->{try{return new String(process.getInputStream().readAllBytes());}catch(Exception e){return e.toString();}});
    }
    @Test void savesBestScoreAndFastestTimeAndKeepsModesSeparate() throws Exception { run("legacy",directory); }
    @Test void resultsSurviveFreshProcessesAndRemainOwnedAndDeduplicated() throws Exception {
        run("write",directory); run("read",directory); run("duplicate",directory); run("collision",directory); run("read",directory);
    }
    @Test void concurrentProcessesCannotDuplicateTheSameRun() throws Exception {
        Process one=child("one",directory),two=child("one",directory);
        assertTrue(one.waitFor(20,TimeUnit.SECONDS)); assertTrue(two.waitFor(20,TimeUnit.SECONDS));
        assertEquals(0,one.exitValue()); assertEquals(0,two.exitValue()); run("single",directory);
    }
    @Test void saveFailuresAreExceptionalAndDoNotClaimSuccess() throws Exception {
        Path blocked=directory.resolve("not-a-directory");Files.writeString(blocked,"preserve me");
        run("failure",blocked);assertEquals("preserve me",Files.readString(blocked));
    }

    @Test void corruptResultsAreReportedWithoutOverwritingExistingData() throws Exception {
        Path file=directory.resolve("results.properties");Files.writeString(file,"unknown.format=preserve-me");
        run("failure",directory);assertEquals("unknown.format=preserve-me",Files.readString(file));
    }

    public static class Probe {
        private static final GameResult.Player A=new GameResult.Player(GameResult.Identity.VERIFIED,"fixture-player-a","alpha");
        private static final GameResult.Player B=new GameResult.Player(GameResult.Identity.VERIFIED,"fixture-player-b","beta");
        private static GameResult result(int id,GameResult.Player owner,String game,String mode,long score,int highest,int completed,GameResult.Outcome outcome,long seconds) {
            return new GameResult(new UUID(0,id),owner,game,game.equals("bomberman")?"Bomberman":"Breakout",mode,
                    score,highest,completed,outcome,Duration.ofSeconds(seconds),Instant.parse("2026-12-02T12:00:00Z"));
        }
        private static GameResult first() { return result(1,A,"bomberman","STORY",500,12,12,GameResult.Outcome.VICTORY,90); }
        private static void check(boolean condition,String message) { if(!condition)throw new AssertionError(message); }
        private static void save(GameResult result)throws Exception { ArcadeRecords.save(result).get(5,TimeUnit.SECONDS); }
        public static void main(String[] args)throws Exception {
            Path directory=Path.of(System.getProperty("csc311.records.directory"));
            String operation=args[0];
            if(operation.equals("failure")) {
                try { save(first());throw new AssertionError("Failed save reported success"); }
                catch(java.util.concurrent.ExecutionException expected) { check(!ArcadeRecords.error().isEmpty(),"Missing error"); }
                return;
            }
            if(operation.equals("legacy")) {
                ArcadeRecords.record("test-story",500,45).get(5,TimeUnit.SECONDS);
                ArcadeRecords.record("test-story",200,30).get(5,TimeUnit.SECONDS);
                ArcadeRecords.record("test-rush",900,60).get(5,TimeUnit.SECONDS);
                Properties saved=new Properties();try(var in=Files.newInputStream(directory.resolve("records.properties"))){saved.load(in);}
                check("500".equals(saved.getProperty("test-story.score")),"Legacy high score");
                check("30.00s".equals(saved.getProperty("test-story.time")),"Legacy time");
                check("900".equals(saved.getProperty("test-rush.score")),"Mode separation"); return;
            }
            if(operation.equals("write")) {
                Files.createDirectories(directory);
                byte[] legacy="bomberman-STORY.score=6000\nbomberman-STORY.time=0.02s\n".getBytes();
                Files.write(directory.resolve("records.properties"),legacy);
                ArcadeRecords.ready().get(5,TimeUnit.SECONDS);
                save(first());
                save(result(2,A,"bomberman","STORY",700,4,3,GameResult.Outcome.DEFEAT,1));
                save(result(3,A,"bomberman","TIME_ATTACK",200,2,1,GameResult.Outcome.TIMEOUT,1));
                save(result(4,A,"breakout","NORMAL",300,5,4,GameResult.Outcome.DEFEAT,1));
                save(result(5,B,"bomberman","STORY",900,12,12,GameResult.Outcome.VICTORY,60));
                save(result(6,GameResult.Player.guest(),"bomberman","STORY",800,3,2,GameResult.Outcome.DEFEAT,1));
                save(result(7,GameResult.Player.unresolved("alpha"),"bomberman","STORY",1000,3,2,GameResult.Outcome.DEFEAT,1));
                save(result(8,A,"bomberman","STORY",600,12,12,GameResult.Outcome.VICTORY,80));
                check(Arrays.equals(legacy,Files.readAllBytes(directory.resolve("records.properties"))),"Legacy file changed");return;
            }
            if(operation.equals("one")) { save(first());return; }
            ArcadeRecords.ready().get(5,TimeUnit.SECONDS);
            var owned=ArcadeRecords.results(A).get(5,TimeUnit.SECONDS);
            if(operation.equals("single")){check(owned.size()==1,"Concurrent duplicate");return;}
            if(operation.equals("duplicate")) {
                byte[] before=Files.readAllBytes(directory.resolve("results.properties"));save(first());save(first());
                check(Arrays.equals(before,Files.readAllBytes(directory.resolve("results.properties"))),"Duplicate rewrote file");return;
            }
            if(operation.equals("collision")) {
                byte[] before=Files.readAllBytes(directory.resolve("results.properties"));
                try {save(result(1,A,"bomberman","STORY",999,12,12,GameResult.Outcome.VICTORY,90));throw new AssertionError("ID collision accepted");}
                catch(java.util.concurrent.ExecutionException expected) {}
                check(Arrays.equals(before,Files.readAllBytes(directory.resolve("results.properties"))),"Collision changed records");return;
            }
            check(owned.size()==5,"Wrong owned result count after restart");
            var summary=ArcadeRecords.summary(A,"bomberman","STORY");
            check(summary.highScore().orElseThrow()==700,"High score mixed with legacy or other players");
            check(summary.completionTime().orElseThrow().equals(Duration.ofSeconds(80)),"Defeat became fastest completion");
            check(ArcadeRecords.summary(A,"breakout","NORMAL").completionTime().isEmpty(),"Breakout losing time qualified");
            check(ArcadeRecords.summary(A,"bomberman","TIME_ATTACK").completionTime().isEmpty(),"Timeout qualified");
            check(ArcadeRecords.summary(B,"bomberman","STORY").highScore().orElseThrow()==900,"Player B separation");
            check(ArcadeRecords.summary(GameResult.Player.guest(),"bomberman","STORY").highScore().orElseThrow()==800,"Guest separation");
            check(ArcadeRecords.summary(GameResult.Player.unresolved("alpha"),"bomberman","STORY").highScore().orElseThrow()==1000,"Unresolved separation");
            GameResult restored=owned.stream().filter(r->r.runId().equals(first().runId())).findFirst().orElseThrow();
            check(restored.equals(first()),"Run fields did not survive restart");
            check(restored.toDashboardMatch().score()==500 && restored.toDashboardRanking(1).username().equals("alpha"),"Dashboard adapters");
        }
    }
}
