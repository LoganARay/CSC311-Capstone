package edu.farmingdale.csc311capstone;

import java.util.ArrayList;
import java.util.List;

/**
 * The secret terminal behind a game's EXTRA menu: the player types a cheat code with the
 * arrow keys. Typing the code turns dev mode on; typing it again turns it off.
 * No JavaFX here (so it can be unit tested); {@link TerminalScreen} draws it.
 *
 * <pre>
 *   terminal = new CheatTerminal(devMode, "DEV MODE ACTIVATED", "DEV MODE OFF",
 *           Arrow.UP, Arrow.RIGHT, Arrow.DOWN, Arrow.DOWN, Arrow.DOWN);
 *   terminal.press(Arrow.UP);  ...  devMode = terminal.isOn();
 * </pre>
 */
public final class CheatTerminal {

    /** An arrow key, with how it's shown on the terminal. */
    public enum Arrow {
        UP("^"), RIGHT(">"), DOWN("v"), LEFT("<");

        private final String symbol;

        Arrow(String symbol) { this.symbol = symbol; }

        public String symbol() { return symbol; }
    }

    /** What a key press did. */
    public enum Result { TYPED, TURNED_ON, TURNED_OFF, WRONG_CODE }

    /** Lines printed when the terminal opens. */
    public static final List<String> HEADER = List.of(
            "ARCADE OS v1.0",
            "ENTER CODE WITH ARROW KEYS",
            "BACKSPACE: ERASE   ESC: EXIT");

    /** The output keeps this many lines (the oldest scroll away). */
    static final int MAX_OUTPUT_LINES = 4;

    private final List<Arrow> code;
    private final String onMessage;
    private final String offMessage;
    private final List<Arrow> typed = new ArrayList<>();
    private final List<String> output = new ArrayList<>();
    private boolean on;
    private String lastMessage = "";

    public CheatTerminal(boolean startsOn, String onMessage, String offMessage, Arrow... code) {
        if (code.length == 0) {
            throw new IllegalArgumentException("A cheat code needs at least one arrow");
        }
        this.on = startsOn;
        this.onMessage = onMessage;
        this.offMessage = offMessage;
        this.code = List.of(code);
        print("DEV MODE IS " + (on ? "ON" : "OFF"));
    }

    /**
     * One arrow key. When as many arrows as the code has are typed, they're checked:
     * the right code flips dev mode, anything else is rejected. Either way the line clears.
     */
    public Result press(Arrow arrow) {
        typed.add(arrow);
        if (typed.size() < code.size()) {
            return Result.TYPED;
        }
        print("> " + typedText());
        Result result;
        if (typed.equals(code)) {
            on = !on;
            print(on ? onMessage : offMessage);
            result = on ? Result.TURNED_ON : Result.TURNED_OFF;
        } else {
            print("INVALID CODE");
            result = Result.WRONG_CODE;
        }
        typed.clear();
        return result;
    }

    /** Backspace: erases the last arrow typed. */
    public void erase() {
        if (!typed.isEmpty()) {
            typed.remove(typed.size() - 1);
        }
    }

    /** Is dev mode on? */
    public boolean isOn() { return on; }

    /** The arrows typed so far on the current line, e.g. "^ > v". */
    public String typedText() {
        List<String> symbols = new ArrayList<>();
        for (Arrow a : typed) {
            symbols.add(a.symbol());
        }
        return String.join(" ", symbols);
    }

    /** Earlier lines of output, oldest first. */
    public List<String> output() { return List.copyOf(output); }

    /** The most recent message (shown highlighted). */
    public String lastMessage() { return lastMessage; }

    private void print(String line) {
        output.add(line);
        lastMessage = line;
        while (output.size() > MAX_OUTPUT_LINES) {
            output.remove(0);
        }
    }
}
