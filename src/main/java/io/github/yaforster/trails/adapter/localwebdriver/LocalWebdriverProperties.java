package io.github.yaforster.trails.adapter.localwebdriver;

import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.ConstructorBinding;

/**
 * External configuration for locally started browser sessions and optional driver executables.
 *
 * @param browserBaseUrl
 *            optional replacement for loopback stage URLs
 * @param fileDownloadTimeout
 *            upper bound for waiting on managed downloads
 * @param headless
 *            whether local browser windows run without a visible UI
 * @param drivers
 *            optional browser-specific absolute driver executable paths
 * @param browserBinaries
 *            optional browser-specific browser executable paths
 */
@ConfigurationProperties("trails.adapter.local-webdriver")
public record LocalWebdriverProperties(URI browserBaseUrl, Duration fileDownloadTimeout, Boolean headless,
        Drivers drivers, BrowserBinaries browserBinaries) {

    public LocalWebdriverProperties(URI browserBaseUrl, Duration fileDownloadTimeout, Boolean headless,
            Drivers drivers) {
        this(browserBaseUrl, fileDownloadTimeout, headless, drivers, null);
    }

    private static final Duration DEFAULT_FILE_DOWNLOAD_TIMEOUT = Duration.ofSeconds(30);

    /** Applies defaults and validates configured local driver executables. */
    @ConstructorBinding
    public LocalWebdriverProperties {
        validateHttpUri(browserBaseUrl);
        fileDownloadTimeout = fileDownloadTimeout == null ? DEFAULT_FILE_DOWNLOAD_TIMEOUT : fileDownloadTimeout;
        headless = headless == null ? false : headless;
        drivers = drivers == null ? new Drivers(null, null, null) : drivers;
        browserBinaries = browserBinaries == null ? new BrowserBinaries(null, null, null) : browserBinaries;
        if (fileDownloadTimeout.isNegative() || fileDownloadTimeout.isZero()
                || fileDownloadTimeout.toMillis() > Integer.MAX_VALUE) {
            throw new IllegalArgumentException(
                    "trails.adapter.local-webdriver.file-download-timeout must be positive and no greater than 2147483647ms");
        }
    }

    /** Optional browser executable paths; unlike driver paths, unusable values are handled at session creation. */
    public record BrowserBinaries(Path chrome, Path edge, Path firefox) {
    }

    int fileDownloadTimeoutMillis() {
        return Math.toIntExact(fileDownloadTimeout.toMillis());
    }

    /**
     * Optional browser-specific executable paths.
     *
     * @param chrome
     *            Chrome driver executable, or null for Selenium Manager
     * @param edge
     *            Edge driver executable, or null for Selenium Manager
     * @param firefox
     *            Firefox driver executable, or null for Selenium Manager
     */
    public record Drivers(Path chrome, Path edge, Path firefox) {

        /**
         * Creates optional absolute executables for Chrome, Edge, and Firefox respectively.
         *
         * @param chrome
         *            Chrome driver executable, or null for Selenium Manager
         * @param edge
         *            Edge driver executable, or null for Selenium Manager
         * @param firefox
         *            Firefox driver executable, or null for Selenium Manager
         */
        public Drivers {
            validate(chrome);
            validate(edge);
            validate(firefox);
        }

        private static void validate(Path executable) {
            if (executable == null) {
                return;
            }
            if (!executable.isAbsolute() || !Files.isRegularFile(executable) || !Files.isExecutable(executable)) {
                throw new IllegalArgumentException(
                        "Configured local WebDriver executable must be an existing executable absolute path");
            }
        }

    }

    private static void validateHttpUri(URI uri) {
        if (uri == null) {
            return;
        }
        if (!uri.isAbsolute() || uri.getHost() == null
                || !("http".equalsIgnoreCase(uri.getScheme()) || "https".equalsIgnoreCase(uri.getScheme()))) {
            throw new IllegalArgumentException(
                    "trails.adapter.local-webdriver.browser-base-url must be an absolute HTTP(S) URL");
        }
    }

}
