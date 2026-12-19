package io.github.yaforster.trails.adapter.localwebdriver;

import io.github.yaforster.trails.adapter.localwebdriver.internal.document.PdfBoxDocumentExecution;
import io.github.yaforster.trails.adapter.localwebdriver.internal.browser.SeleniumBrowserSession;
import io.github.yaforster.trails.adapter.localwebdriver.internal.execution.BrowserExecutionFactory;
import io.github.yaforster.trails.core.test.Browser;
import io.github.yaforster.trails.core.test.BrowserExecution;
import io.github.yaforster.trails.core.test.DriverProvider;
import java.io.IOException;
import java.io.File;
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
        Optional<Path> executable = Optional.ofNullable(properties.drivers()
                                                                  .chrome());
        if (executable.isEmpty()) {
            return new ChromeDriver(options);
        }
        File driverFile = executable.get()
                                    .toFile();
        ChromeDriverService service = new ChromeDriverService.Builder().usingDriverExecutable(driverFile)
                                                                       .build();
        return new ChromeDriver(service, options);
    }

    private EdgeDriver edgeDriver(Path downloadDirectory) {
        EdgeOptions options = edgeOptions(downloadDirectory);
        Optional<Path> executable = Optional.ofNullable(properties.drivers()
                                                                  .edge());
        if (executable.isEmpty()) {
            return new EdgeDriver(options);
        }
        File driverFile = executable.get()
                                    .toFile();
        EdgeDriverService service = new EdgeDriverService.Builder().usingDriverExecutable(driverFile)
                                                                   .build();
        return new EdgeDriver(service, options);
    }

    private FirefoxDriver firefoxDriver(Path downloadDirectory) {
        FirefoxOptions options = firefoxOptions(downloadDirectory);
        Optional<Path> executable = Optional.ofNullable(properties.drivers()
                                                                  .firefox());
        if (executable.isEmpty()) {
            return new FirefoxDriver(options);
        }
        File driverFile = executable.get()
                                    .toFile();
        GeckoDriverService service = new GeckoDriverService.Builder().usingDriverExecutable(driverFile)
                                                                     .build();
        return new FirefoxDriver(service, options);
    }

    ChromeOptions chromeOptions(Path downloadDirectory) {
        ChromeOptions options = new ChromeOptions();
        configureChromiumDownloads(options, downloadDirectory);
        if (properties.headless()) {
            options.addArguments("--headless=new");
        }
        Path configuredBinary = properties.browserBinaries()
                                          .chrome();
        Optional<Path> binary = usableBrowserBinary(configuredBinary);
        binary.map(Path::toFile)
              .ifPresent(options::setBinary);
        return options;
    }

    EdgeOptions edgeOptions(Path downloadDirectory) {
        EdgeOptions options = new EdgeOptions();
        configureChromiumDownloads(options, downloadDirectory);
        if (properties.headless()) {
            options.addArguments("--headless=new");
        }
        Path configuredBinary = properties.browserBinaries()
                                          .edge();
        Optional<Path> binary = usableBrowserBinary(configuredBinary);
        binary.map(Path::toFile)
              .ifPresent(options::setBinary);
        return options;
    }

    FirefoxOptions firefoxOptions(Path downloadDirectory) {
        FirefoxOptions options = new FirefoxOptions();
        configureFirefoxDownloads(options, downloadDirectory);
        if (properties.headless()) {
            options.addArguments("--headless");
        }
        Path configuredBinary = properties.browserBinaries()
                                          .firefox();
        Optional<Path> binary = usableBrowserBinary(configuredBinary);
        binary.ifPresent(options::setBinary);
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
