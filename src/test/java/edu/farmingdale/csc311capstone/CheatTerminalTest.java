package edu.farmingdale.csc311capstone;

import edu.farmingdale.csc311capstone.CheatTerminal.Arrow;
import edu.farmingdale.csc311capstone.CheatTerminal.Result;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CheatTerminalTest {

    private static final Arrow[] BLACKJACK = {Arrow.UP, Arrow.RIGHT, Arrow.DOWN, Arrow.DOWN, Arrow.DOWN};
    private static final Arrow[] SNAKE = {Arrow.RIGHT, Arrow.RIGHT, Arrow.DOWN, Arrow.RIGHT, Arrow.UP};

    private static Result type(CheatTerminal terminal, Arrow... arrows) {
        Result last = null;
        for (Arrow a : arrows) {
            last = terminal.press(a);
        }
        return last;
    }

    @Test
    void theCodeTurnsDevModeOnThenOff() {
        CheatTerminal t = new CheatTerminal(false, "DEV MODE ACTIVATED", "DEV MODE OFF", BLACKJACK);
        assertEquals(Result.TURNED_ON, type(t, BLACKJACK));
        assertTrue(t.isOn());
        assertEquals("DEV MODE ACTIVATED", t.lastMessage());
        assertEquals(Result.TURNED_OFF, type(t, BLACKJACK));
        assertFalse(t.isOn());
        assertEquals("DEV MODE OFF", t.lastMessage());
    }

    @Test
    void snakeHasItsOwnCodeAndMessage() {
        CheatTerminal t = new CheatTerminal(false, "INFINITE APPLES AND INSTANT SECRET ROOM", "DEV MODE OFF", SNAKE);
        assertEquals(Result.WRONG_CODE, type(t, BLACKJACK));
        assertFalse(t.isOn());
        assertEquals(Result.TURNED_ON, type(t, SNAKE));
        assertEquals("INFINITE APPLES AND INSTANT SECRET ROOM", t.lastMessage());
    }

    @Test
    void aWrongCodeIsRejectedAndTheLineClears() {
        CheatTerminal t = new CheatTerminal(false, "ON", "OFF", BLACKJACK);
        assertEquals(Result.TYPED, type(t, Arrow.UP, Arrow.UP));
        assertEquals("^ ^", t.typedText());
        assertEquals(Result.WRONG_CODE, type(t, Arrow.UP, Arrow.UP, Arrow.UP));
        assertEquals("INVALID CODE", t.lastMessage());
        assertEquals("", t.typedText());
        assertEquals(Result.TURNED_ON, type(t, BLACKJACK));   // a fresh try still works
    }

    @Test
    void backspaceErasesAMistake() {
        CheatTerminal t = new CheatTerminal(false, "ON", "OFF", BLACKJACK);
        type(t, Arrow.UP, Arrow.LEFT);
        t.erase();
        assertEquals("^", t.typedText());
        assertEquals(Result.TURNED_ON, type(t, Arrow.RIGHT, Arrow.DOWN, Arrow.DOWN, Arrow.DOWN));
    }

    @Test
    void reopeningRemembersDevModeIsOn() {
        CheatTerminal t = new CheatTerminal(true, "ON", "OFF", BLACKJACK);
        assertTrue(t.isOn());
        assertEquals("DEV MODE IS ON", t.lastMessage());
        assertEquals(Result.TURNED_OFF, type(t, BLACKJACK));
    }

    @Test
    void outputKeepsOnlyTheLatestLines() {
        CheatTerminal t = new CheatTerminal(false, "ON", "OFF", BLACKJACK);
        for (int i = 0; i < 10; i++) {
            type(t, BLACKJACK);
        }
        assertEquals(CheatTerminal.MAX_OUTPUT_LINES, t.output().size());
        assertEquals("OFF", t.output().get(t.output().size() - 1));
    }
}
