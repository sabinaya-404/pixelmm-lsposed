package com.sabinaya.pixelmm;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/** Per-hook runtime failure circuit breaker. */
final class FailureGuard {

    static final int MAX_RUNTIME_FAILURES_PER_HOOK = 20;

    private static final Map<String, AtomicInteger> FAILURES = new ConcurrentHashMap<>();
    private static final Set<String> DISABLED = ConcurrentHashMap.newKeySet();

    private FailureGuard() {
    }

    static boolean isDisabled(String hook) {
        return DISABLED.contains(hook);
    }

    /** Records one runtime failure. Returns true only for the call that trips the breaker. */
    static boolean recordFailure(String hook) {
        if (DISABLED.contains(hook)) return false;
        int failures = FAILURES
                .computeIfAbsent(hook, k -> new AtomicInteger())
                .incrementAndGet();
        return failures >= MAX_RUNTIME_FAILURES_PER_HOOK && DISABLED.add(hook);
    }

    /**
     * Records one successful callback, restarting the count. Only consecutive failures
     * trip the breaker, which matters for per-frame hooks such as the round cap.
     */
    static void recordSuccess(String hook) {
        FAILURES.remove(hook);
    }

    /** Starts a fresh generation: no hook starts disabled after an install or hot reload. */
    static void resetForGeneration() {
        FAILURES.clear();
        DISABLED.clear();
    }

    /** Test-only: clears all failure counts and disabled hooks between tests. */
    static void resetForTest() {
        resetForGeneration();
    }
}
