package dev.android.dynamicisland.island;

/** Tracks rotation-only handoffs and makes callbacks from an older handoff harmless. */
final class RotationTransitionState {
    enum Phase {
        IDLE,
        EXITING,
        WAITING_FOR_LAYOUT,
        ENTERING
    }

    private int rotation = -1;
    private long generation;
    private Phase phase = Phase.IDLE;

    boolean observeRotation(int currentRotation) {
        if (rotation == -1) {
            rotation = currentRotation;
            return false;
        }
        if (rotation == currentRotation) {
            return false;
        }
        rotation = currentRotation;
        if (phase == Phase.IDLE || phase == Phase.ENTERING) {
            generation++;
            phase = Phase.EXITING;
        }
        return true;
    }

    long generation() {
        return generation;
    }

    boolean isCurrent(long candidate) {
        return generation == candidate && phase != Phase.IDLE;
    }

    Phase phase() {
        return phase;
    }

    void setPhase(long candidate, Phase next) {
        if (isCurrent(candidate)) {
            phase = next;
        }
    }

    void finish(long candidate) {
        if (isCurrent(candidate)) {
            phase = Phase.IDLE;
        }
    }

    boolean inProgress() {
        return phase != Phase.IDLE;
    }
}
