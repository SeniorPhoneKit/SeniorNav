package app.phueber.seniornav;

import java.util.Locale;

/**
 * How firmly Back and Home must be pressed, and the decision for one touch.
 * With TAP the buttons are ordinary buttons. With SHORT and LONG a press counts
 * once the finger has rested on the button for {@link Mode#holdMs}, so a finger
 * that brushes over the bar does nothing. Pure, so it is unit tested; Bar feeds
 * it the touches and runs the clock.
 */
final class Press {
    enum Mode {
        TAP("tap", 0), SHORT("short", 300), LONG("long", 600);

        /** As stored, backed up and sent by automation. */
        final String id;
        final int holdMs;

        Mode(String id, int holdMs) {
            this.id = id;
            this.holdMs = holdMs;
        }
    }

    /**
     * How far the finger may wander while it rests. Three times Android's usual
     * touch slop (8dp), so a trembling finger still presses, while a finger
     * sliding across the bar is soon past it.
     */
    static final int WANDER_DP = 24;

    private final float wanderPx;
    private float startX, startY;
    private boolean waiting;

    Press(float wanderPx) {
        this.wanderPx = wanderPx;
    }

    void down(float x, float y) {
        startX = x;
        startY = y;
        waiting = true;
    }

    /** Whether the press is still on; once the finger has slid away it stays off until the next down. */
    boolean move(float x, float y) {
        float dx = x - startX, dy = y - startY;
        if (dx * dx + dy * dy > wanderPx * wanderPx) waiting = false;
        return waiting;
    }

    /** Cancelled or a second finger. */
    void cancel() {
        waiting = false;
    }

    /**
     * The finger lifted after resting this long: true if the press counts and
     * has not yet. On a busy phone the lift can be handled before the clock
     * that calls {@link #held}; a press that was long enough must not be lost.
     */
    boolean lifted(long restedMs, int holdMs) {
        boolean counts = waiting && restedMs >= holdMs;
        waiting = false;
        return counts;
    }

    /** The hold time is over: true if the press counts, at most once per touch. */
    boolean held() {
        boolean counts = waiting;
        waiting = false;
        return counts;
    }

    /** A stored id or an automation extra (German "tippen", "kurz", "lang" too), else null. */
    static Mode parse(String value) {
        if (value == null) return null;
        switch (value.trim().toLowerCase(Locale.ROOT)) {
            case "tap": case "tippen": return Mode.TAP;
            case "short": case "kurz": return Mode.SHORT;
            case "long": case "lang": return Mode.LONG;
            default: return null;
        }
    }
}
