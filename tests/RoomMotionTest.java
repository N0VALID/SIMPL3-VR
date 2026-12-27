package io.github.n0valid.simpl3vr;

import org.junit.Test;
import static org.junit.Assert.*;

public class RoomMotionTest {
    private static final float EPS = 0.00001f;
    private final RoomMotion motion = new RoomMotion();

    @Test public void movementFollowsHeadAndStrafesToTheRight() {
        assertTrue(motion.step(0, 0, 0, 1, 0, 1, 0.02f));
        assertEquals(0, motion.nextX, EPS);
        assertEquals(0.018f, motion.nextZ, EPS);
        assertTrue(motion.step(0, 0, 1, 0, 0, 1, 0.02f));
        assertEquals(0.018f, motion.nextX, EPS);
        assertTrue(motion.step(0, 0, 1, 0, 1, 0, 0.02f));
        assertEquals(0, motion.nextX, EPS);
        assertEquals(-0.018f, motion.nextZ, EPS);
    }

    @Test public void diagonalAndPitchedGazeHaveSameSpeedAndFramesAreCapped() {
        assertTrue(motion.step(0, 0, 0.3f, 0.4f, 1, 1, 0.02f));
        assertEquals(0.018, Math.hypot(motion.nextX, motion.nextZ), EPS);
        assertTrue(motion.step(0, 0, 0, 1, 0, -1, 9f));
        assertEquals(-0.036f, motion.nextZ, EPS);
    }

    @Test public void idleOrUnreliableTrackingNeverMovesView() {
        assertFalse(motion.step(1, 0, 0, 1, 0, 0, 0.02f));
        assertFalse(motion.step(1, 0, 0, 0.01f, 0, 1, 0.02f));
        assertFalse(motion.step(1, 0, Float.NaN, 1, 0, 1, 0.02f));
        assertFalse(motion.step(1, 0, 1, 0, 0, 1, -1f));
        assertEquals(1, motion.nextX, EPS);
        assertEquals(0, motion.nextZ, EPS);
    }

    @Test public void stopsBeforePanelAndRespectsPhysicalMovementOutsideBounds() {
        assertTrue(motion.step(1.999f, 0.649f, 0, 1, 1, 1, 0.02f));
        assertEquals(2f, motion.nextX, EPS);
        assertEquals(0.65f, motion.nextZ, EPS);
        assertFalse(motion.step(0, 1, 0, 1, 0, 1, 0.02f));
        assertTrue(motion.step(0, 1, 0, 1, 0, -1, 0.02f));
        assertEquals(0.982f, motion.nextZ, EPS);
        assertFalse(motion.step(-2, -3, 0, 1, -1, -1, 0.02f));
    }

    @Test public void snapsOnceUntilReleaseAndRequiresNeutralAfterReset() {
        assertFalse(motion.ready(0, 1, 0, false));
        assertFalse(motion.ready(0, 0, 0, false));
        assertTrue(motion.ready(0, 0, 1, false));
        assertEquals(30, motion.snapTurn(1));
        assertEquals(0, motion.snapTurn(1));
        assertEquals(0, motion.snapTurn(-1));
        assertEquals(0, motion.snapTurn(0));
        assertEquals(-30, motion.snapTurn(-1));
        motion.requireNeutral();
        assertFalse(motion.ready(0, 0, 0, true));
        assertFalse(motion.ready(0, 0, -1, false));
        assertFalse(motion.ready(0, 0, 0, false));
        assertTrue(motion.ready(1, 0, 0, false));
    }
}
