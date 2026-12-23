package com.sabinaya.pixelmm;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class DiagnosticsReportTest {

    @Test
    public void reportContainsDeviceVersionSettingsAndLogInstructions() {
        String report = DiagnosticsReport.build(
                "0.4.0", "Xiaomi 2201117TG", 33, "baseline",
                "TKQ1.221114.001", "V816.0.11.0.TGKMIXM",
                true, false);

        assertTrue(report.contains("PixelMM device report"));
        assertTrue(report.contains("version=0.4.0"));
        assertTrue(report.contains("device=Xiaomi 2201117TG"));
        assertTrue(report.contains("sdk=33"));
        assertTrue(report.contains("profile=baseline"));
        assertTrue(report.contains("build=TKQ1.221114.001"));
        assertTrue(report.contains("incremental=V816.0.11.0.TGKMIXM"));
        assertTrue(report.contains("media_cards=true"));
        assertTrue(report.contains("controlcenter=false"));
        assertTrue(report.contains(DiagnosticsReport.STATUS_HINT));
        assertTrue(report.contains("hooks=unknown"));
        assertFalse(report.contains("statusUpdatedAt="));
    }
}
