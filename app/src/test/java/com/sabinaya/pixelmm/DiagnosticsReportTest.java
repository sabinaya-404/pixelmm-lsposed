package com.sabinaya.pixelmm;

import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class DiagnosticsReportTest {

    @Test
    public void reportContainsDeviceVersionSettingsAndHookStatus() {
        String report = DiagnosticsReport.build(
                "0.3.2", "Xiaomi 2201117TG", 33, "baseline",
                "TKQ1.221114.001", "V816.0.11.0.TGKMIXM",
                true, false,
                "core=3/3 panel=2/2 lastFailure=none", "2026-12-22 22:51");

        assertTrue(report.contains("version=0.3.2"));
        assertTrue(report.contains("device=Xiaomi 2201117TG"));
        assertTrue(report.contains("sdk=33"));
        assertTrue(report.contains("profile=baseline"));
        assertTrue(report.contains("build=TKQ1.221114.001"));
        assertTrue(report.contains("incremental=V816.0.11.0.TGKMIXM"));
        assertTrue(report.contains("media_cards=true"));
        assertTrue(report.contains("controlcenter=false"));
        assertTrue(report.contains("hooks=core=3/3 panel=2/2"));
        assertTrue(report.contains("statusUpdatedAt=2026-12-22 22:51"));
    }

    @Test
    public void reportFallsBackWhenNoStatusWasPersisted() {
        String report = DiagnosticsReport.build(
                "0.3.2", "Xiaomi 2201117TG", 34, "unknown",
                "build", "incremental", true, true, null, "never");

        assertTrue(report.contains("hooks=" + DiagnosticsReport.NO_STATUS));
        assertTrue(report.contains(DiagnosticsReport.STATUS_HINT));
    }
}
