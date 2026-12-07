package com.sabinaya.pixelmm;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Runtime circuit breaker, kept separate from {@link Diag} (which only logs).
 * Counts runtime callback failures per hook; once a hook reaches the limit it
 * stays disabled for the rest of the SystemUI process lifetime. Thread-safe:
 * exactly one caller observes the trip.
 */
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
}
