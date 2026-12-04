package edu.farmingdale.csc311capstone.SpaceInvaders.extermination;

import edu.farmingdale.csc311capstone.SpaceInvaders.classic.Alien;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static edu.farmingdale.csc311capstone.SpaceInvaders.extermination.GameSettings.*;

/**
 * Turns level pieces into level text and back: shot settings ("key=value ..."), path points, enemy lines and
 * wave lines. Extermination.saveLevel() and loadLevel() use these to write and read a whole level.
 */
public final class LevelText {
    private LevelText() {
    }

    /** A shot phase's settings as level text, with its boss attack settings too when it's a boss's. */
    static String phaseText(ShotPhase p, boolean boss) {
        String shots = phaseText(p);
        if (p.getShape() != BulletShape.ORB) {
            shots += " shape=" + p.getShape();
        }
        if (p.getPicture() != null) {
            shots += " pic=" + p.getPicture().name;
            if (p.getPictureSize() != 1) {
                shots += " picsize=" + Math.round(p.getPictureSize() * 100);
            }
        }
        if (p.getWave() > 0) {
            shots += String.format(Locale.ROOT, " wave=%d waverate=%.1f", Math.round(p.getWave()), p.getWaveRate());
        }
        if (p.hasFromSpot()) {
            shots += String.format(Locale.ROOT, " from=%d,%d", Math.round(p.getFromX()), Math.round(p.getFromY()));
        }
        if (p.isTogether()) {
            shots += " together=yes";
        }
        if (p.getDelay() > 0) {
            shots += String.format(Locale.ROOT, " delay=%.1f", p.getDelay());
        }
        if (!p.getAtPoints().isEmpty()) {
            List<String> places = new ArrayList<>();
            for (int point : p.getAtPoints()) {
                places.add(String.valueOf(point));
            }
            shots += " atpoint=" + String.join(",", places);
        }
        if (p.getVolleys() > 0) {
            shots += " volleys=" + p.getVolleys();
        }
        if (!boss) {
            return shots;
        }
        String card = String.format(Locale.ROOT, " cardhp=%d move=%s hop=%.1f", p.getCardHealth(), p.getMove(), p.getHop());
        if (!p.getMovePath().isEmpty()) {
            List<String> points = new ArrayList<>();
            for (double[] point : p.getMovePath()) {
                points.add(pointText(point[0], point[1], point[2]));
            }
            card += String.format(Locale.ROOT, " movespeed=%d moveloop=%s movepath=%s",
                    Math.round(p.getMoveSpeed()), p.isMoveBounce() ? "bounce" : p.isMoveLoop() ? "yes" : "no", String.join(";", points));
        }
        return p.getCardName().isEmpty() ? shots + card : shots + card + " name=" + p.getCardName().replace(' ', '_');
    }

    /**
     * One attack (shot phase) as a PHASE line of level text, so it can be copied and pasted into
     * another enemy or boss, or kept in a text file to reuse.
     */
    public static String attackText(ShotPhase p) {
        return "PHASE " + phaseText(p, true);
    }

    /**
     * Adds an attack copied with {@link #attackText} to the end of an enemy's phases and returns it.
     * Throws IllegalArgumentException if the text isn't an attack or the enemy is full.
     */
    public static ShotPhase pasteAttack(EnemyDesign design, String text) {
        String line = text == null ? "" : text.strip();
        if (line.toUpperCase().startsWith("PHASE")) {
            line = line.substring("PHASE".length()).strip();
        }
        if (line.isEmpty() || line.contains("\n") || !line.contains("shot=")) {
            throw new IllegalArgumentException("that isn't a copied attack");
        }
        if (design.getPhases().size() >= MAX_PHASES) {
            throw new IllegalArgumentException("it already has " + MAX_PHASES + " phases");
        }
        Map<String, String> settings = readSettings(line);
        ShotPhase phase = design.addPhase();
        try {
            parsePhaseSettings(settings, phase);
        } catch (RuntimeException e) {
            design.getPhases().remove(phase);
            throw new IllegalArgumentException("that isn't a copied attack (" + e.getMessage() + ")", e);
        }
        return phase;
    }

    /** A shot phase's shot settings as level text. */
    static String phaseText(ShotPhase p) {
        List<String> steps = new ArrayList<>();
        for (BulletStep step : p.getSteps()) {
            steps.add(String.format(Locale.ROOT, "%.2f/%d/%d/%d/%d/%s/%d", step.getTime(), Math.round(step.getSpeed()),
                    Math.round(step.getAccel()), Math.round(step.getCurve()), Math.round(step.getTurn()),
                    step.isAim() ? "aim" : "no", step.getSplit()));
        }
        return String.format(Locale.ROOT,
                "lasts=%.1f shot=%s bullets=%d spread=%d bulletSpeed=%d every=%.2f spin=%d size=%.0f color=%s bounces=%d"
                        + " aim=%s direction=%d sweep=%d swing=%d beam=%.1f width=%d accel=%d curve=%d steps=%s",
                p.getDuration(), p.getPattern(), p.getBulletCount(), Math.round(p.getSpread()),
                Math.round(p.getBulletSpeed()), p.getFireInterval(), Math.round(p.getSpin()), p.getBulletSize(),
                p.getColor(), p.getBounces(), p.getAim(), Math.round(p.getDirection()), Math.round(p.getSweep()),
                Math.round(p.getSwing()), p.getBeamTime(), Math.round(p.getWallWidth()),
                Math.round(p.getAccel()), Math.round(p.getCurve()), String.join(";", steps));
    }

    /** A point as level text: "x,y", or "x,y@seconds" when it's a stop. */
    static String pointText(double x, double y, double stopTime) {
        String point = Math.round(x) + "," + Math.round(y);
        return stopTime > 0 ? point + String.format(Locale.ROOT, "@%.1f", stopTime) : point;
    }

    /**
     * Reads a "WAVE number after=cleared/started wait=seconds" line, adding waves up to that number,
     * and returns the wave's index.
     */
    static int parseWaveLine(String line, List<Wave> waves) {
        String[] words = line.split("\\s+");
        if (words.length < 2) {
            throw new IllegalArgumentException("WAVE needs a number, like WAVE 2");
        }
        int number = Integer.parseInt(words[1]);
        if (number < 1) {
            throw new IllegalArgumentException("wave numbers start at 1");
        }
        while (waves.size() < number) {
            waves.add(new Wave());
        }
        Wave wave = waves.get(number - 1);
        for (int i = 2; i < words.length; i++) {
            String[] keyValue = words[i].split("=", 2);
            if (keyValue.length != 2) {
                throw new IllegalArgumentException("expected key=value but found \"" + words[i] + "\"");
            }
            switch (keyValue[0]) {
                case "after" -> wave.setAfterCleared(!keyValue[1].equalsIgnoreCase("started"));
                case "wait" -> wave.setWait(Double.parseDouble(keyValue[1]));
                case "bomb" -> wave.setDropsBomb(keyValue[1].equalsIgnoreCase("yes"));
                default -> throw new IllegalArgumentException("unknown wave setting \"" + keyValue[0] + "\"");
            }
        }
        return number - 1;
    }

    /** Reads one line of level text into an enemy design. */
    static EnemyDesign parseEnemyLine(String line) {
        // Everything after "path=" is the list of points; the rest is the type and key=value settings
        String path = "";
        int pathStart = pathStart(line);
        if (pathStart >= 0) {
            path = line.substring(pathStart + "path=".length()).strip();
            line = line.substring(0, pathStart).strip();
        }
        String[] words = line.split("\\s+", 2);
        Alien.Type type = Alien.Type.valueOf(words[0].toUpperCase());
        Map<String, String> settings = readSettings(words.length > 1 ? words[1] : "");
        if (!settings.containsKey("start")) {
            throw new IllegalArgumentException("missing start=x,y");
        }
        double[] start = parsePoint(settings.get("start"));
        EnemyDesign design = new EnemyDesign(type, start[0], start[1]);
        design.setStopTime(0, start[2]);
        if (settings.containsKey("speed")) design.setSpeed(Double.parseDouble(settings.get("speed")));
        if (settings.containsKey("count")) design.setCount(Integer.parseInt(settings.get("count")));
        if (settings.containsKey("when")) design.setFollowsSpawn(settings.get("when").equalsIgnoreCase("spawned"));
        if (settings.containsKey("repeats")) design.setRepeats(Integer.parseInt(settings.get("repeats")));
        if (settings.containsKey("gap")) design.setRepeatGap(Double.parseDouble(settings.get("gap")));
        if (settings.containsKey("next")) design.setRepeatAfterGone(settings.get("next").equalsIgnoreCase("gone"));
        if (settings.containsKey("hp")) design.setHealth(Integer.parseInt(settings.get("hp")));
        if (settings.containsKey("formation")) design.setFormation(Formation.valueOf(settings.get("formation").toUpperCase()));
        if (settings.containsKey("spacing")) design.setSpacing(Double.parseDouble(settings.get("spacing")));
        if (settings.containsKey("face")) design.setFacesMovement(settings.get("face").equalsIgnoreCase("yes"));
        if (settings.containsKey("point")) {
            String point = settings.get("point").toLowerCase();
            design.setPointing(point.equals("head") ? Pointing.HEAD_FIRST : point.equals("feet") ? Pointing.FEET_FIRST : Pointing.UPRIGHT);
        }
        if (settings.containsKey("spawn")) design.setSpawnTime(Double.parseDouble(settings.get("spawn")));
        if (settings.containsKey("loop")) design.setLoop(settings.get("loop").equalsIgnoreCase("yes"));
        if (settings.containsKey("boss")) design.setBoss(settings.get("boss").equalsIgnoreCase("yes"));
        parsePhaseSettings(settings, design.getPhases().get(0));
        // Levels saved before first= existed fire their first shot after half an interval, as they did then
        design.setFirstShotDelay(settings.containsKey("first")
                ? Double.parseDouble(settings.get("first")) : design.getPhases().get(0).getFireInterval() / 2);
        if (settings.containsKey("fire")) design.setFireOnlyWhenStopped(settings.get("fire").equalsIgnoreCase("stopped"));
        if (!path.isEmpty()) {
            for (String point : path.split("\\s+")) {
                double[] xy = parsePoint(point);
                design.startStroke();
                design.addWaypoint(xy[0], xy[1]);
                design.setStopTime(design.getWaypoints().size(), xy[2]);
            }
        }
        return design;
    }

    /**
     * Where the enemy's own "path=" starts in a line, or -1. It has to start a word, so a boss
     * attack's "movepath=" isn't taken for it.
     */
    static int pathStart(String line) {
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("(^|\\s)path=").matcher(line);
        return m.find() ? m.start() + m.group(1).length() : -1;
    }

    /** Reads "key=value key=value ..." into a map. */
    static Map<String, String> readSettings(String text) {
        Map<String, String> settings = new HashMap<>();
        if (text.isBlank()) {
            return settings;
        }
        for (String word : text.strip().split("\\s+")) {
            String[] keyValue = word.split("=", 2);
            if (keyValue.length != 2) {
                throw new IllegalArgumentException("expected key=value but found \"" + word + "\"");
            }
            settings.put(keyValue[0], keyValue[1]);
        }
        return settings;
    }

    /** Applies the shot settings found in the map to a phase; the ones left out keep their values. */
    static void parsePhaseSettings(Map<String, String> settings, ShotPhase phase) {
        if (settings.containsKey("lasts")) phase.setDuration(Double.parseDouble(settings.get("lasts")));
        if (settings.containsKey("shot")) phase.setPattern(Pattern.valueOf(settings.get("shot").toUpperCase()));
        if (settings.containsKey("bullets")) phase.setBulletCount(Integer.parseInt(settings.get("bullets")));
        if (settings.containsKey("spread")) phase.setSpread(Double.parseDouble(settings.get("spread")));
        if (settings.containsKey("bulletSpeed")) phase.setBulletSpeed(Double.parseDouble(settings.get("bulletSpeed")));
        if (settings.containsKey("every")) phase.setFireInterval(Double.parseDouble(settings.get("every")));
        if (settings.containsKey("spin")) phase.setSpin(Double.parseDouble(settings.get("spin")));
        if (settings.containsKey("accel")) phase.setAccel(Double.parseDouble(settings.get("accel")));
        if (settings.containsKey("curve")) phase.setCurve(Double.parseDouble(settings.get("curve")));
        if (settings.containsKey("size")) phase.setBulletSize(Double.parseDouble(settings.get("size")));
        if (settings.containsKey("color")) phase.setColor(BulletColor.valueOf(settings.get("color").toUpperCase()));
        if (settings.containsKey("bounces")) phase.setBounces(Integer.parseInt(settings.get("bounces")));
        // shot= above already gave the pattern's usual aim, so levels from before aim= play the same
        if (settings.containsKey("aim")) phase.setAim(Aim.valueOf(settings.get("aim").toUpperCase()));
        if (settings.containsKey("direction")) phase.setDirection(Double.parseDouble(settings.get("direction")));
        if (settings.containsKey("sweep")) phase.setSweep(Double.parseDouble(settings.get("sweep")));
        if (settings.containsKey("swing")) phase.setSwing(Double.parseDouble(settings.get("swing")));
        if (settings.containsKey("beam")) phase.setBeamTime(Double.parseDouble(settings.get("beam")));
        if (settings.containsKey("width")) phase.setWallWidth(Double.parseDouble(settings.get("width")));
        if (settings.containsKey("shape")) phase.setShape(BulletShape.valueOf(settings.get("shape").toUpperCase()));
        if (settings.containsKey("pic")) phase.setPicture(BulletPicture.bulletPicture(settings.get("pic")));
        if (settings.containsKey("picsize")) phase.setPictureSize(Double.parseDouble(settings.get("picsize")) / 100);
        if (settings.containsKey("wave")) phase.setWave(Double.parseDouble(settings.get("wave")));
        if (settings.containsKey("waverate")) phase.setWaveRate(Double.parseDouble(settings.get("waverate")));
        if (settings.containsKey("from")) {
            double[] spot = parsePoint(settings.get("from"));
            phase.setFromSpot(spot[0], spot[1]);
        }
        if (settings.containsKey("together")) phase.setTogether(settings.get("together").equalsIgnoreCase("yes"));
        if (settings.containsKey("atpoint")) {
            phase.clearAtPoints();
            for (String point : settings.get("atpoint").split(",")) {
                if (!point.isBlank() && !phase.getAtPoints().contains(Integer.parseInt(point.strip()))) {
                    phase.toggleAtPoint(Integer.parseInt(point.strip()));
                }
            }
        }
        if (settings.containsKey("volleys")) phase.setVolleys(Integer.parseInt(settings.get("volleys")));
        if (settings.containsKey("delay")) phase.setDelay(Double.parseDouble(settings.get("delay")));
        if (settings.containsKey("cardhp")) phase.setCardHealth(Integer.parseInt(settings.get("cardhp")));
        if (settings.containsKey("move")) phase.setMove(BossMove.valueOf(settings.get("move").toUpperCase()));
        if (settings.containsKey("movespeed")) phase.setMoveSpeed(Double.parseDouble(settings.get("movespeed")));
        if (settings.containsKey("moveloop")) {
            phase.setMoveLoop(!settings.get("moveloop").equalsIgnoreCase("no"));
            phase.setMoveBounce(settings.get("moveloop").equalsIgnoreCase("bounce"));
        }
        if (settings.containsKey("movepath") && !settings.get("movepath").isBlank()) {
            phase.getMovePath().clear();
            for (String point : settings.get("movepath").split(";")) {
                double[] xy = parsePoint(point);
                int index = phase.addMovePoint(xy[0], xy[1]);
                phase.setMoveStop(index, xy[2]);
            }
        }
        if (settings.containsKey("hop")) phase.setHop(Double.parseDouble(settings.get("hop")));
        if (settings.containsKey("name")) phase.setCardName(settings.get("name").replace('_', ' '));
        if (settings.containsKey("steps") && !settings.get("steps").isBlank()) {
            phase.getSteps().clear();
            for (String stepText : settings.get("steps").split(";")) {
                String[] f = stepText.split("/");
                if (f.length != 6 && f.length != 7) {
                    throw new IllegalArgumentException("a bullet step needs at/speed/accel/curve/turn/aim/split but found \"" + stepText + "\"");
                }
                BulletStep step = phase.addStep();
                step.setTime(Double.parseDouble(f[0]));
                step.setSpeed(Double.parseDouble(f[1]));
                step.setAccel(Double.parseDouble(f[2]));
                step.setCurve(Double.parseDouble(f[3]));
                step.setTurn(Double.parseDouble(f[4]));
                step.setAim(f[5].equalsIgnoreCase("aim"));
                if (f.length == 7) step.setSplit(Integer.parseInt(f[6]));
            }
        }
    }

    /** Reads "x,y" or "x,y@seconds" into {x, y, seconds}; seconds is 0 when there's no stop. */
    static double[] parsePoint(String text) {
        String[] pointAndStop = text.split("@", 2);
        String[] parts = pointAndStop[0].split(",");
        if (parts.length != 2) {
            throw new IllegalArgumentException("expected a point like 120,80 or 120,80@2 but found \"" + text + "\"");
        }
        double stop = pointAndStop.length == 2 ? Double.parseDouble(pointAndStop[1]) : 0;
        return new double[]{Double.parseDouble(parts[0]), Double.parseDouble(parts[1]), stop};
    }
}
