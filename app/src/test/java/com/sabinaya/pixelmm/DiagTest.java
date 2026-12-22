package com.sabinaya.pixelmm;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import java.util.concurrent.atomic.AtomicInteger;

import org.junit.Before;
import org.junit.Test;

public class DiagTest {

    @Before
    public void resetDiag() {
        Diag.resetForTest();
    }

    @Test
    public void repeatedFailureForTheSameHookAndTargetIsDeduplicated() {
        String key = Diag.key("animate", "method SquigglyProgress#setAnimate(boolean)");

        assertTrue(Diag.markOnce(key));
        assertFalse(Diag.markOnce(key));
        assertFalse(Diag.markOnce(key));
    }

    @Test
    public void differentHooksAreNotSilencedByEachOther() {
        String target = "method SquigglyProgress#draw(Canvas)";

        assertNotEquals(Diag.key("animate", target), Diag.key("roundcap", target));

        assertTrue(Diag.markOnce(Diag.key("animate", target)));
        assertTrue(Diag.markOnce(Diag.key("roundcap", target)));
        assertFalse(Diag.markOnce(Diag.key("animate", target)));
    }

    @Test
    public void loggingNeverThrowsWhenTheLoggerFails() {
        Diag.setLogger(new Diag.Logger() {
            @Override
            public void log(String message) {
                throw new RuntimeException("logger failure probe");
            }

            @Override
            public void log(Throwable t) {
                throw new RuntimeException("logger failure probe");
            }
        });
        try {
            Diag.log("logger failure probe");
            Diag.log(new RuntimeException("logger failure probe"));
            Diag.fail("install", "probe", new RuntimeException("logger failure probe"));
            Diag.summary(0, 3);
        } finally {
            Diag.setLogger(null);
        }
    }

    @Test
    public void profileClassifiesOnlySdk33AsBaseline() {
        assertEquals("baseline", Diag.profile(33));
        assertEquals("unknown", Diag.profile(34));
        assertEquals("unknown", Diag.profile(32));
    }

    @Test
    public void statusStartsAsNotReported() {
        assertEquals("core=not reported panel=not reported lastFailure=none", Diag.statusLine());
    }

    @Test
    public void statusCapturesSummariesAndLastFailure() {
        Diag.summary(2, 3);
        Diag.panelSummary(1, 2);
        Diag.fail("animate", "SeekBarObserver#onChanged",
                new IllegalStateException("missing method"));

        String status = Diag.statusLine();
        assertTrue(status.contains("core=2/3"));
        assertTrue(status.contains("panel=1/2"));
        assertTrue(status.contains("hook=animate"));
        assertTrue(status.contains("IllegalStateException"));
    }

    @Test
    public void statusListenerRunsOnEveryStatusChange() {
        AtomicInteger calls = new AtomicInteger();
        Diag.setStatusListener(calls::incrementAndGet);

        Diag.summary(3, 3);
        Diag.panelSummary(2, 2);
        Diag.fail("animate", "target", new RuntimeException("probe"));

        assertEquals(3, calls.get());
    }

    @Test
    public void failingStatusListenerDoesNotBreakReporting() {
        Diag.setStatusListener(() -> {
            throw new RuntimeException("listener failure probe");
        });

        Diag.summary(1, 3);
        Diag.panelSummary(0, 2);
        Diag.fail("animate", "target", new RuntimeException("probe"));

        assertTrue(Diag.statusLine().contains("core=1/3"));
    }

    @Test
    public void differentTargetsWithinOneHookAreIndependent() {
        String seekBar = "field MediaViewHolder#seekBar";
        String strokeWidth = "field SquigglyProgress#strokeWidth";

        assertEquals("drawable/" + seekBar, Diag.key("drawable", seekBar));

        assertTrue(Diag.markOnce(Diag.key("drawable", seekBar)));
        assertTrue(Diag.markOnce(Diag.key("drawable", strokeWidth)));
        assertFalse(Diag.markOnce(Diag.key("drawable", seekBar)));
    }
}
