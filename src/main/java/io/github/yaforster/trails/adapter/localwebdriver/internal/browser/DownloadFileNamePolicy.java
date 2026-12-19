package io.github.yaforster.trails.adapter.localwebdriver.internal.browser;

final class DownloadFileNamePolicy {

    private DownloadFileNamePolicy() {}

    static boolean isBrowserTemporary(String name) {
        return name.startsWith(".com.microsoft.Edge.") || name.startsWith(".com.google.Chrome.")
                || name.startsWith(".org.chromium.Chromium.");
    }

    static boolean isDownloadInProgress(String name) {
        return name.endsWith(".part") || name.endsWith(".crdownload") || name.endsWith(".download");
    }

}
