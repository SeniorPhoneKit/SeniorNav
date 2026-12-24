package app.phueber.seniornav;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class PressTest {
    private final Press press = new Press(24);

    @Test public void aRestingFingerCountsOnce() {
        press.down(100, 20);
        assertTrue(press.held());
        assertFalse(press.held());
    }

    @Test public void aTremblingFingerStillCounts() {
        press.down(100, 20);
        assertTrue(press.move(110, 28));
        assertTrue(press.move(92, 10));
        assertTrue(press.held());
    }

    @Test public void aFingerFlyingOverDoesNot() {
        press.down(100, 20);
        assertFalse(press.move(130, 20));
        assertFalse(press.held());
    }

    @Test public void slidingBackDoesNotReviveIt() {
        press.down(100, 20);
        press.move(100, 60);
        assertFalse(press.move(100, 20));
        assertFalse(press.held());
    }

    @Test public void liftedEarlyDoesNot() {
        press.down(100, 20);
        press.cancel();
        assertFalse(press.held());
    }

    @Test public void aLongEnoughPressCountsEvenIfTheClockIsLate() {
        press.down(100, 20);
        assertTrue(press.lifted(320, 300));
        assertFalse(press.held());
    }

    @Test public void aLiftNeverCountsTwiceOrTooEarlyOrAfterSliding() {
        press.down(100, 20);
        assertTrue(press.held());
        assertFalse(press.lifted(320, 300));
        press.down(100, 20);
        assertFalse(press.lifted(299, 300));
        assertFalse(press.held());
        press.down(100, 20);
        press.move(200, 20);
        assertFalse(press.lifted(500, 300));
    }

    @Test public void theNextTouchStartsAfresh() {
        press.down(100, 20);
        press.move(200, 20);
        press.down(200, 20);
        assertTrue(press.held());
    }

    @Test public void nothingWithoutATouch() {
        assertFalse(press.held());
    }

    @Test public void parsesModes() {
        for (Press.Mode m : Press.Mode.values()) assertEquals(m, Press.parse(m.id));
        assertEquals(Press.Mode.SHORT, Press.parse(" Kurz "));
        assertEquals(Press.Mode.LONG, Press.parse("LANG"));
        assertEquals(Press.Mode.TAP, Press.parse("tippen"));
        assertNull(Press.parse("hard"));
        assertNull(Press.parse(null));
    }
}
