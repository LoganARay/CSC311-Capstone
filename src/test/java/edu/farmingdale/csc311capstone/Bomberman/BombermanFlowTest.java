package edu.farmingdale.csc311capstone.Bomberman;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.*;
import java.util.concurrent.TimeUnit;

class BombermanFlowTest {
    @Test void completeJavaFxGameFlow()throws Exception{
        Path log=Path.of(System.getProperty("java.io.tmpdir"),"bomberman-flow-probe.log");
        var p=new ProcessBuilder(Path.of(System.getProperty("java.home"),"bin","java").toString(),
                "--enable-native-access=ALL-UNNAMED","-cp",System.getProperty("surefire.test.class.path",System.getProperty("java.class.path")),
                BombermanFlowProbe.class.getName()).redirectErrorStream(true).redirectOutput(log.toFile()).start();
        boolean done=p.waitFor(60,TimeUnit.SECONDS);if(!done)p.destroyForcibly();
        assertTrue(done,"Bomberman flow probe timed out: "+log);
        assertEquals(0,p.exitValue(),()->{try{return Files.readString(log);}catch(Exception e){return e.toString();}});
        assertTrue(Files.readString(log).contains("BOMBERMAN FLOW PASSED"));
    }
}
