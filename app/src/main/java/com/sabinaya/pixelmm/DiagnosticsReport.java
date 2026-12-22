package com.sabinaya.pixelmm;

/** Builds the plain-text diagnostic report users paste into bug reports. */
final class DiagnosticsReport {

    static final String NO_STATUS = "unknown";

    static final String STATUS_HINT =
            "paste the PixelMM summary lines from LSPosed Manager logs";

    private DiagnosticsReport() {
    }

    static String build(String version, String device, int sdk, String profile,
                        String buildDisplay, String incremental,
                        boolean mediaCards, boolean controlCenter,
                        String hookStatus, String statusUpdatedAt) {
        String status = hookStatus == null || hookStatus.isEmpty() ? NO_STATUS : hookStatus;
        StringBuilder report = new StringBuilder();
        report.append("PixelMM diagnostics\n");
        report.append("version=").append(version).append('\n');
        report.append("device=").append(device).append('\n');
        report.append("sdk=").append(sdk).append('\n');
        report.append("profile=").append(profile).append('\n');
        report.append("build=").append(buildDisplay).append('\n');
        report.append("incremental=").append(incremental).append('\n');
        report.append("media_cards=").append(mediaCards).append('\n');
        report.append("controlcenter=").append(controlCenter).append('\n');
        report.append("hooks=").append(status);
        if (NO_STATUS.equals(status)) {
            report.append(" (").append(STATUS_HINT).append(')');
        }
        report.append('\n');
        report.append("statusUpdatedAt=").append(statusUpdatedAt);
        return report.toString();
    }
}
