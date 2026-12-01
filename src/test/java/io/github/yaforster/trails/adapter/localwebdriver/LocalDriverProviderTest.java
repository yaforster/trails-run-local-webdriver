package io.github.yaforster.trails.adapter.localwebdriver;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.yaforster.trails.core.test.Browser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Map;
import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.io.TempDir;
import org.slf4j.LoggerFactory;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.edge.EdgeOptions;
import org.openqa.selenium.firefox.FirefoxOptions;

class LocalDriverProviderTest {

    @TempDir
    Path directory;

    @Test
    void shouldSetOnlySelectedBrowserBinaryAndKeepOtherOptionsUnset() throws IOException {
        Path chrome = executable("chrome");
        Path edge = executable("edge");
        Path firefox = executable("firefox");
        LocalWebdriverProperties properties = properties(
                new LocalWebdriverProperties.BrowserBinaries(chrome, edge, firefox));
        Path downloads = directory.resolve("downloads");

        ChromeOptions chromeOptions = new LocalDriverProvider(Browser.CHROME, properties).chromeOptions(downloads);
        EdgeOptions edgeOptions = new LocalDriverProvider(Browser.EDGE, properties).edgeOptions(downloads);
        FirefoxOptions firefoxOptions = new LocalDriverProvider(Browser.FIREFOX, properties).firefoxOptions(downloads);

        assertThat(binary(chromeOptions, "goog:chromeOptions")).isEqualTo(chrome.toString());
        assertThat(binary(edgeOptions, "ms:edgeOptions")).isEqualTo(edge.toString());
        assertThat(binary(firefoxOptions, "moz:firefoxOptions")).isEqualTo(firefox.toString());
    }

    @Test
    void shouldLeaveBinaryUnsetWhenPathIsDirectory() throws IOException {
        Path directoryPath = Files.createDirectory(directory.resolve("not-a-browser"));
        LocalWebdriverProperties properties = properties(
                new LocalWebdriverProperties.BrowserBinaries(directoryPath, null, null));
        assertThat(binary(new LocalDriverProvider(Browser.CHROME, properties).chromeOptions(directory),
                "goog:chromeOptions")).isNull();
    }

    @Test
    void shouldLeaveBinaryUnsetWhenFileIsMissing() {
        Path missing = directory.resolve("missing-browser");
        LocalWebdriverProperties properties = properties(
                new LocalWebdriverProperties.BrowserBinaries(null, null, missing));
        assertThat(binary(new LocalDriverProvider(Browser.FIREFOX, properties).firefoxOptions(directory),
                "moz:firefoxOptions")).isNull();
    }

    @Test
    void shouldIgnoreBinaryConfiguredForAnotherBrowser() throws IOException {
        Path chrome = executable("chrome");
        assertThat(binary(new LocalDriverProvider(Browser.EDGE,
                properties(new LocalWebdriverProperties.BrowserBinaries(chrome, null, null))).edgeOptions(directory),
                "ms:edgeOptions")).isNull();
    }

    @Test
    void shouldRejectExecutableRelativeOverrideAndWarn() throws IOException {
        Path executable = executable("relative-browser");
        Path workingDirectory = Path.of("")
                                    .toAbsolutePath();
        Assumptions.assumeTrue(workingDirectory.getRoot()
                                               .equals(executable.toAbsolutePath()
                                                                 .getRoot()),
                "Relative fixture must share the working directory's filesystem root");
        Path relative = workingDirectory.relativize(executable.toAbsolutePath());
        Assumptions.assumeTrue(Files.isRegularFile(relative) && Files.isExecutable(relative),
                "Relative fixture must resolve to an executable from the process working directory");
        try (LogCapture capture = new LogCapture()) {
            assertThat(binary(new LocalDriverProvider(Browser.CHROME,
                    properties(new LocalWebdriverProperties.BrowserBinaries(relative, null, null))).chromeOptions(
                            directory),
                    "goog:chromeOptions")).isNull();
            assertThat(capture.appender.list).anySatisfy(event -> assertThat(event.getLevel()).isEqualTo(Level.WARN));
        }
    }

    @Test
    void shouldWarnForAbsoluteRegularFileWithoutExecutionPermissionWhenFilesystemSupportsIt() throws IOException {
        Path nonExecutable = Files.createFile(directory.resolve("non-executable-browser"));
        nonExecutable.toFile()
                     .setExecutable(false);
        Assumptions.assumeFalse(Files.isExecutable(nonExecutable),
                "Filesystem does not represent a regular file without execution permission");
        try (LogCapture capture = new LogCapture()) {
            assertThat(binary(new LocalDriverProvider(Browser.FIREFOX,
                    properties(new LocalWebdriverProperties.BrowserBinaries(null, null, nonExecutable))).firefoxOptions(
                            directory),
                    "moz:firefoxOptions")).isNull();
            assertThat(capture.appender.list).anySatisfy(event -> assertThat(event.getLevel()).isEqualTo(Level.WARN));
        }
    }

    @Test
    void shouldNotWarnWhenBrowserBinaryIsOmitted() {
        LocalWebdriverProperties properties = properties(
                new LocalWebdriverProperties.BrowserBinaries(null, null, null));
        try (LogCapture capture = new LogCapture()) {
            assertThat(binary(new LocalDriverProvider(Browser.EDGE, properties).edgeOptions(directory),
                    "ms:edgeOptions")).isNull();
            assertThat(capture.appender.list).isEmpty();
        }
    }

    private Path executable(String name) throws IOException {
        Path path = Files.createFile(directory.resolve(name));
        path.toFile()
            .setExecutable(true);
        return path;
    }

    private LocalWebdriverProperties properties(LocalWebdriverProperties.BrowserBinaries binaries) {
        return new LocalWebdriverProperties(null, Duration.ofSeconds(30), false,
                new LocalWebdriverProperties.Drivers(null, null, null), binaries);
    }

    private String binary(org.openqa.selenium.Capabilities options, String capability) {
        Object browserOptions = options.asMap()
                                       .get(capability);
        if (!(browserOptions instanceof Map<?, ?> values)) {
            return null;
        }
        Object binary = values.get("binary");
        return binary instanceof String path ? path : null;
    }

    private static final class LogCapture implements AutoCloseable {
        private final Logger logger = (Logger) LoggerFactory.getLogger(LocalDriverProvider.class);
        private final ListAppender<ILoggingEvent> appender = new ListAppender<>();

        private LogCapture() {
            appender.setContext(logger.getLoggerContext());
            appender.start();
            logger.addAppender(appender);
        }

        @Override
        public void close() {
            logger.detachAppender(appender);
            appender.stop();
        }
    }
}
