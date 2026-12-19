package dev.android.dynamicisland.island;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class RotationTransitionStateTest {
    @Test
    public void onlyRotationChangesStartAHandoff() {
        RotationTransitionState state = new RotationTransitionState();

        assertFalse(state.observeRotation(0));
        assertFalse(state.observeRotation(0));
        assertTrue(state.observeRotation(1));
        assertEquals(RotationTransitionState.Phase.EXITING, state.phase());
        assertFalse(state.observeRotation(1));
    }

    @Test
    public void newerRotationInvalidatesEveryOlderCallback() {
        RotationTransitionState state = new RotationTransitionState();
        state.observeRotation(0);

        assertTrue(state.observeRotation(1));
        long first = state.generation();
        assertTrue(state.observeRotation(2));
        long second = state.generation();

        state.setPhase(first, RotationTransitionState.Phase.ENTERING);
        state.finish(first);

        assertFalse(state.isCurrent(first));
        assertTrue(state.isCurrent(second));
        assertEquals(RotationTransitionState.Phase.EXITING, state.phase());
        state.finish(second);
        assertFalse(state.inProgress());
    }
}
