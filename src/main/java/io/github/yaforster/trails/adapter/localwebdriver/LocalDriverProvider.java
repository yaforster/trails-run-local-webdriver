package io.github.yaforster.trails.adapter.localwebdriver;

import io.github.yaforster.trails.adapter.localwebdriver.internal.document.PdfBoxDocumentExecution;
import io.github.yaforster.trails.adapter.localwebdriver.internal.browser.SeleniumBrowserSession;
import io.github.yaforster.trails.adapter.localwebdriver.internal.execution.BrowserExecutionFactory;
import io.github.yaforster.trails.core.test.Browser;
import io.github.yaforster.trails.core.test.BrowserExecution;
import io.github.yaforster.trails.core.test.DriverProvider;
import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Files;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeDriverService;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.edge.EdgeDriver;
import org.openqa.selenium.edge.EdgeDriverService;
import org.openqa.selenium.edge.EdgeOptions;
import org.openqa.selenium.firefox.FirefoxDriver;
import org.openqa.selenium.firefox.FirefoxOptions;
import org.openqa.selenium.firefox.FirefoxProfile;
import org.openqa.selenium.firefox.GeckoDriverService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Starts one local browser through a configured executable or Selenium Manager. */
final class LocalDriverProvider implements DriverProvider {

    private static final Logger LOGGER = LoggerFactory.getLogger(LocalDriverProvider.class);
    private final Browser browser;
    private final LocalWebdriverProperties properties;

    LocalDriverProvider(Browser browser, LocalWebdriverProperties properties) {
        this.browser = Objects.requireNonNull(browser, "Browser is required");
        this.properties = Objects.requireNonNull(properties, "Local WebDriver properties are required");
    }

    @Override
    public Optional<BrowserExecution> createDriver() {
        Path downloadDirectory = createDownloadDirectory();
        Optional<BrowserExecution> execution = BrowserExecutionFactory.createWithBrowserSessionFactory(
                "Local " + browser, () -> createWebDriver(downloadDirectory), ignored -> {
                }, driver -> SeleniumBrowserSession.withFileSystemDownloads(driver,
                        properties.fileDownloadTimeoutMillis(), downloadDirectory),
                new PdfBoxDocumentExecution());
        if (execution.isEmpty()) {
            deleteUnusedDownloadDirectory(downloadDirectory);
        }
        return execution;
    }

    private WebDriver createWebDriver(Path downloadDirectory) {
        return switch (browser) {
            case CHROME -> chromeDriver(downloadDirectory);
            case EDGE -> edgeDriver(downloadDirectory);
            case FIREFOX -> firefoxDriver(downloadDirectory);
        };
    }

    private ChromeDriver chromeDriver(Path downloadDirectory) {
        ChromeOptions options = chromeOptions(downloadDirectory);
        Path executable = properties.drivers()
                                    .chrome();
        return executable == null
                ? new ChromeDriver(options)
                : new ChromeDriver(new ChromeDriverService.Builder().usingDriverExecutable(executable.toFile())
                                                                    .build(),
                        options);
    }

    private EdgeDriver edgeDriver(Path downloadDirectory) {
        EdgeOptions options = edgeOptions(downloadDirectory);
        Path executable = properties.drivers()
                                    .edge();
        return executable == null
                ? new EdgeDriver(options)
                : new EdgeDriver(new EdgeDriverService.Builder().usingDriverExecutable(executable.toFile())
                                                                .build(),
                        options);
    }

    private FirefoxDriver firefoxDriver(Path downloadDirectory) {
        FirefoxOptions options = firefoxOptions(downloadDirectory);
        Path executable = properties.drivers()
                                    .firefox();
        return executable == null
                ? new FirefoxDriver(options)
                : new FirefoxDriver(new GeckoDriverService.Builder().usingDriverExecutable(executable.toFile())
                                                                    .build(),
                        options);
    }

    ChromeOptions chromeOptions(Path downloadDirectory) {
        ChromeOptions options = new ChromeOptions();
        configureChromiumDownloads(options, downloadDirectory);
        if (properties.headless()) {
            options.addArguments("--headless=new");
        }
        usableBrowserBinary(properties.browserBinaries()
                                      .chrome()).map(Path::toFile)
                                                .ifPresent(options::setBinary);
        return options;
    }

    EdgeOptions edgeOptions(Path downloadDirectory) {
        EdgeOptions options = new EdgeOptions();
        configureChromiumDownloads(options, downloadDirectory);
        if (properties.headless()) {
            options.addArguments("--headless=new");
        }
        usableBrowserBinary(properties.browserBinaries()
                                      .edge()).map(Path::toFile)
                                              .ifPresent(options::setBinary);
        return options;
    }

    FirefoxOptions firefoxOptions(Path downloadDirectory) {
        FirefoxOptions options = new FirefoxOptions();
        configureFirefoxDownloads(options, downloadDirectory);
        if (properties.headless()) {
            options.addArguments("--headless");
        }
        usableBrowserBinary(properties.browserBinaries()
                                      .firefox()).ifPresent(options::setBinary);
        return options;
    }

    private Optional<Path> usableBrowserBinary(Path executable) {
        if (executable == null) {
            return Optional.empty();
        }
        if (!executable.isAbsolute() || !Files.isRegularFile(executable) || !Files.isExecutable(executable)) {
            LOGGER.warn("Ignoring unusable {} browser binary path: {}", browser, executable);
            return Optional.empty();
        }
        return Optional.of(executable);
    }

    private void configureChromiumDownloads(org.openqa.selenium.chromium.ChromiumOptions<?> options,
            Path downloadDirectory) {
        options.setExperimentalOption("prefs",
                Map.of("download.default_directory", downloadDirectory.toString(), "download.directory_upgrade", true,
                        "download.prompt_for_download", false, "safebrowsing.enabled", true));
    }

    private void configureFirefoxDownloads(FirefoxOptions options, Path downloadDirectory) {
        FirefoxProfile profile = new FirefoxProfile();
        profile.setPreference("browser.download.dir", downloadDirectory.toString());
        profile.setPreference("browser.download.folderList", 2);
        profile.setPreference("browser.helperApps.neverAsk.saveToDisk",
                "application/octet-stream,application/pdf,text/plain");
        options.setProfile(profile);
    }

    private Path createDownloadDirectory() {
        try {
            return Files.createTempDirectory("trails-local-webdriver-");
        } catch (IOException exception) {
            throw new IllegalStateException("Could not create a local browser download directory.", exception);
        }
    }

    private void deleteUnusedDownloadDirectory(Path downloadDirectory) {
        try {
            Files.deleteIfExists(downloadDirectory);
        } catch (IOException exception) {
            throw new IllegalStateException("Could not clear the unused local browser download directory.", exception);
        }
    }

}
