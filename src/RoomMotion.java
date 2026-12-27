package io.github.n0valid.simpl3vr;

/** Controller motion in metres, on the horizontal plane of the immersive library. */
final class RoomMotion {
    private static final double SPEED = 0.9;
    private static final double MAX_FRAME_SECONDS = 0.04;
    private boolean waitingForNeutral = true;
    private boolean turnHeld;
    float nextX, nextZ;

    void requireNeutral() {
        waitingForNeutral = true;
        turnHeld = false;
    }

    boolean ready(int side, int ahead, int turn, boolean center) {
        // A stick held while dismissing a system overlay must not start moving the player.
        if (!waitingForNeutral) return true;
        if (side == 0 && ahead == 0 && turn == 0 && !center) waitingForNeutral = false;
        return false;
    }

    int snapTurn(int direction) {
        int degrees = turnHeld ? 0 : direction * 30;
        turnHeld = direction != 0;
        return degrees;
    }

    boolean step(float x, float z, float forwardX, float forwardZ,
                 int side, int ahead, float seconds) {
        nextX = x;
        nextZ = z;
        if (!Float.isFinite(x) || !Float.isFinite(z) ||
                !Float.isFinite(seconds) || seconds <= 0 || (side == 0 && ahead == 0)) return false;

        // Ignore a near-vertical gaze, where the horizontal heading becomes unstable.
        double headingLength = Math.hypot(forwardX, forwardZ);
        if (!Double.isFinite(headingLength) || headingLength < 0.05) return false;
        double scale = SPEED * Math.min(seconds, MAX_FRAME_SECONDS)
                / (headingLength * Math.hypot(side, ahead));
        float dx = (float) ((forwardX * ahead + forwardZ * side) * scale);
        float dz = (float) ((forwardZ * ahead - forwardX * side) * scale);
        nextX = advance(x, dx, -2f, 2f);
        // Stop short of the curved panel, including its nearer edges.
        nextZ = advance(z, dz, -3f, 0.65f);
        return x != nextX || z != nextZ;
    }

    private static float advance(float position, float change, float min, float max) {
        // Physical movement may already be beyond a bound. Never pull the user back abruptly.
        if (change > 0) return Math.max(position, Math.min(position + change, max));
        return Math.min(position, Math.max(position + change, min));
    }
}
