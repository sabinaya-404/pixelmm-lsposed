package com.sabinaya.pixelmm;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Before;
import org.junit.Test;

public class FailureGuardTest {

    @Before
    public void resetGuard() {
        FailureGuard.resetForTest();
    }

    @Test
    public void belowThresholdDoesNotDisable() {
        String hook = "hook";

        for (int i = 0; i < FailureGuard.MAX_RUNTIME_FAILURES_PER_HOOK - 1; i++) {
            assertFalse(FailureGuard.recordFailure(hook));
        }

        assertFalse(FailureGuard.isDisabled(hook));
    }

    @Test
    public void tripsAtThresholdExactlyOnce() {
        String hook = "hook";

        for (int i = 0; i < FailureGuard.MAX_RUNTIME_FAILURES_PER_HOOK - 1; i++) {
            assertFalse(FailureGuard.recordFailure(hook));
        }

        assertTrue(FailureGuard.recordFailure(hook));
        assertTrue(FailureGuard.isDisabled(hook));

        assertFalse(FailureGuard.recordFailure(hook));
        assertTrue(FailureGuard.isDisabled(hook));
    }

    @Test
    public void successResetsTheFailureCount() {
        String hook = "roundcap";

        for (int i = 0; i < FailureGuard.MAX_RUNTIME_FAILURES_PER_HOOK - 1; i++) {
            assertFalse(FailureGuard.recordFailure(hook));
        }
        FailureGuard.recordSuccess(hook);

        assertFalse(FailureGuard.recordFailure(hook));
        assertFalse(FailureGuard.isDisabled(hook));
    }

    @Test
    public void hooksAreIndependent() {
        String tripped = "hook-a";
        String healthy = "hook-b";

        for (int i = 0; i < FailureGuard.MAX_RUNTIME_FAILURES_PER_HOOK; i++) {
            FailureGuard.recordFailure(tripped);
        }

        assertTrue(FailureGuard.isDisabled(tripped));
        assertFalse(FailureGuard.isDisabled(healthy));
        assertFalse(FailureGuard.recordFailure(healthy));
        assertFalse(FailureGuard.isDisabled(healthy));
    }

    @Test
    public void unseenHookIsNotDisabled() {
        assertFalse(FailureGuard.isDisabled("never-seen"));
    }
}
