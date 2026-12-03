package edu.farmingdale.csc311capstone.Bomberman;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.*;
import java.util.concurrent.TimeUnit;

class BombermanFlowTest {
    @org.junit.jupiter.api.io.TempDir Path directory;
    @Test void completeJavaFxGameFlow()throws Exception{
        Path log=Path.of(System.getProperty("java.io.tmpdir"),"bomberman-flow-probe.log");
        var p=new ProcessBuilder(Path.of(System.getProperty("java.home"),"bin","java").toString(),
                "--enable-native-access=ALL-UNNAMED","-Dcsc311.records.directory="+directory.resolve("records"),"-Duser.home="+directory,"-cp",System.getProperty("surefire.test.class.path",System.getProperty("java.class.path")),
                BombermanFlowProbe.class.getName()).redirectErrorStream(true).redirectOutput(log.toFile()).start();
        boolean done=p.waitFor(60,TimeUnit.SECONDS);if(!done)p.destroyForcibly();
        assertTrue(done,"Bomberman flow probe timed out: "+log);
        assertEquals(0,p.exitValue(),()->{try{return Files.readString(log);}catch(Exception e){return e.toString();}});
        assertTrue(Files.readString(log).contains("BOMBERMAN FLOW PASSED"));
        Path restartedLog=directory.resolve("restart.log");
        var restarted=new ProcessBuilder(Path.of(System.getProperty("java.home"),"bin","java").toString(),
                "--enable-native-access=ALL-UNNAMED","-Dcsc311.records.directory="+directory.resolve("records"),
                "-Duser.home="+directory,"-cp",System.getProperty("surefire.test.class.path",System.getProperty("java.class.path")),
                BombermanFlowProbe.class.getName(),"--verify-saved").redirectErrorStream(true).redirectOutput(restartedLog.toFile()).start();
        boolean reopened=restarted.waitFor(20,TimeUnit.SECONDS);if(!reopened)restarted.destroyForcibly();
        assertTrue(reopened,"Restart probe timed out");
        assertEquals(0,restarted.exitValue(),()->{try{return Files.readString(restartedLog);}catch(Exception e){return e.toString();}});
        assertTrue(Files.readString(restartedLog).contains("BOMBERMAN RESTART VERIFIED"));
    }
}
