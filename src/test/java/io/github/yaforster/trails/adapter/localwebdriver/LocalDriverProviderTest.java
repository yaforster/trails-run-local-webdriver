package io.github.yaforster.trails.adapter.localwebdriver;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.yaforster.trails.core.test.Browser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Map;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.edge.EdgeOptions;
import org.openqa.selenium.firefox.FirefoxOptions;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

class LocalDriverProviderTest {

    @TempDir
    Path directory;

    @Test
    @DisplayName("Chrome uses its configured browser binary")
    void shouldSetChromeBinary() throws IOException {
        Path chrome = Files.createFile(directory.resolve("chrome"));
        Path edge = Files.createFile(directory.resolve("edge"));
        Path firefox = Files.createFile(directory.resolve("firefox"));
        chrome.toFile()
              .setExecutable(true);
        edge.toFile()
            .setExecutable(true);
        firefox.toFile()
               .setExecutable(true);
        LocalWebdriverProperties.BrowserBinaries binaries = new LocalWebdriverProperties.BrowserBinaries(chrome, edge,
                firefox);
        LocalWebdriverProperties properties = new LocalWebdriverProperties(null, Duration.ofSeconds(30), false,
                new LocalWebdriverProperties.Drivers(null, null, null), binaries);
        LocalDriverProvider provider = new LocalDriverProvider(Browser.CHROME, properties);

        ChromeOptions options = provider.chromeOptions(directory);

        Map<?, ?> chromeOptions = (Map<?, ?>) options.getCapability("goog:chromeOptions");
        assertThat(chromeOptions.get("binary")).isEqualTo(chrome.toString());
    }

    @Test
    @DisplayName("Edge uses its configured browser binary")
    void shouldSetEdgeBinary() throws IOException {
        Path edge = Files.createFile(directory.resolve("edge"));
        Path chrome = Files.createFile(directory.resolve("chrome"));
        Path firefox = Files.createFile(directory.resolve("firefox"));
        chrome.toFile()
              .setExecutable(true);
        edge.toFile()
            .setExecutable(true);
        firefox.toFile()
               .setExecutable(true);
        LocalWebdriverProperties.BrowserBinaries binaries = new LocalWebdriverProperties.BrowserBinaries(chrome, edge,
                firefox);
        LocalWebdriverProperties properties = new LocalWebdriverProperties(null, Duration.ofSeconds(30), false,
                new LocalWebdriverProperties.Drivers(null, null, null), binaries);
        LocalDriverProvider provider = new LocalDriverProvider(Browser.EDGE, properties);

        EdgeOptions options = provider.edgeOptions(directory);

        Map<?, ?> edgeOptions = (Map<?, ?>) options.getCapability("ms:edgeOptions");
        assertThat(edgeOptions.get("binary")).isEqualTo(edge.toString());
    }

    @Test
    @DisplayName("Firefox uses its configured browser binary")
    void shouldSetFirefoxBinary() throws IOException {
        Path firefox = Files.createFile(directory.resolve("firefox"));
        Path chrome = Files.createFile(directory.resolve("chrome"));
        Path edge = Files.createFile(directory.resolve("edge"));
        chrome.toFile()
              .setExecutable(true);
        edge.toFile()
            .setExecutable(true);
        firefox.toFile()
               .setExecutable(true);
        LocalWebdriverProperties.BrowserBinaries binaries = new LocalWebdriverProperties.BrowserBinaries(chrome, edge,
                firefox);
        LocalWebdriverProperties properties = new LocalWebdriverProperties(null, Duration.ofSeconds(30), false,
                new LocalWebdriverProperties.Drivers(null, null, null), binaries);
        LocalDriverProvider provider = new LocalDriverProvider(Browser.FIREFOX, properties);

        FirefoxOptions options = provider.firefoxOptions(directory);

        Map<?, ?> firefoxOptions = (Map<?, ?>) options.getCapability("moz:firefoxOptions");
        assertThat(firefoxOptions.get("binary")).isEqualTo(firefox.toString());
    }

    @Test
    @DisplayName("A directory is not used as a browser binary")
    void shouldLeaveBinaryUnsetWhenPathIsDirectory() throws IOException {
        Path directoryPath = Files.createDirectory(directory.resolve("not-a-browser"));
        LocalWebdriverProperties.BrowserBinaries binaries = new LocalWebdriverProperties.BrowserBinaries(directoryPath,
                null, null);
        LocalWebdriverProperties properties = new LocalWebdriverProperties(null, Duration.ofSeconds(30), false,
                new LocalWebdriverProperties.Drivers(null, null, null), binaries);
        LocalDriverProvider provider = new LocalDriverProvider(Browser.CHROME, properties);

        ChromeOptions options = provider.chromeOptions(directory);

        Map<?, ?> chromeOptions = (Map<?, ?>) options.getCapability("goog:chromeOptions");
        assertThat(chromeOptions.get("binary")).isNull();
    }

    @Test
    @DisplayName("A missing browser binary is left unset")
    void shouldLeaveBinaryUnsetWhenFileIsMissing() {
        Path missing = directory.resolve("missing-browser");
        LocalWebdriverProperties.BrowserBinaries binaries = new LocalWebdriverProperties.BrowserBinaries(null, null,
                missing);
        LocalWebdriverProperties properties = new LocalWebdriverProperties(null, Duration.ofSeconds(30), false,
                new LocalWebdriverProperties.Drivers(null, null, null), binaries);
        LocalDriverProvider provider = new LocalDriverProvider(Browser.FIREFOX, properties);

        FirefoxOptions options = provider.firefoxOptions(directory);

        Map<?, ?> firefoxOptions = (Map<?, ?>) options.getCapability("moz:firefoxOptions");
        assertThat(firefoxOptions.get("binary")).isNull();
    }

    @Test
    @DisplayName("Edge ignores the Chrome binary")
    void shouldIgnoreBinaryConfiguredForAnotherBrowser() throws IOException {
        Path chrome = Files.createFile(directory.resolve("chrome"));
        chrome.toFile()
              .setExecutable(true);
        LocalWebdriverProperties.BrowserBinaries binaries = new LocalWebdriverProperties.BrowserBinaries(chrome, null,
                null);
        LocalWebdriverProperties properties = new LocalWebdriverProperties(null, Duration.ofSeconds(30), false,
                new LocalWebdriverProperties.Drivers(null, null, null), binaries);
        LocalDriverProvider provider = new LocalDriverProvider(Browser.EDGE, properties);

        EdgeOptions options = provider.edgeOptions(directory);

        Map<?, ?> edgeOptions = (Map<?, ?>) options.getCapability("ms:edgeOptions");
        assertThat(edgeOptions.get("binary")).isNull();
    }

    @Test
    @ExtendWith(OutputCaptureExtension.class)
    @DisplayName("A relative browser binary produces a warning")
    void shouldWarnForRelativeBrowserBinary(CapturedOutput output) throws IOException {
        Path executable = Files.createFile(directory.resolve("relative-browser"));
        executable.toFile()
                  .setExecutable(true);
        Path workingDirectory = Path.of("")
                                    .toAbsolutePath();
        Assumptions.assumeTrue(workingDirectory.getRoot()
                                               .equals(executable.toAbsolutePath()
                                                                 .getRoot()),
                "Relative fixture must share the working directory's filesystem root");
        Path relative = workingDirectory.relativize(executable.toAbsolutePath());
        Assumptions.assumeTrue(Files.isRegularFile(relative) && Files.isExecutable(relative),
                "Relative fixture must resolve to an executable from the process working directory");
        LocalWebdriverProperties.BrowserBinaries binaries = new LocalWebdriverProperties.BrowserBinaries(relative, null,
                null);
        LocalWebdriverProperties properties = new LocalWebdriverProperties(null, Duration.ofSeconds(30), false,
                new LocalWebdriverProperties.Drivers(null, null, null), binaries);
        LocalDriverProvider provider = new LocalDriverProvider(Browser.CHROME, properties);

        provider.chromeOptions(directory);

        assertThat(output).contains("Ignoring unusable CHROME browser binary path");
    }

    @Test
    @DisplayName("A relative browser binary is left unset")
    void shouldLeaveRelativeBrowserBinaryUnset() throws IOException {
        Path executable = Files.createFile(directory.resolve("relative-browser"));
        executable.toFile()
                  .setExecutable(true);
        Path workingDirectory = Path.of("")
                                    .toAbsolutePath();
        Assumptions.assumeTrue(workingDirectory.getRoot()
                                               .equals(executable.toAbsolutePath()
                                                                 .getRoot()));
        Path relative = workingDirectory.relativize(executable.toAbsolutePath());
        Assumptions.assumeTrue(Files.isRegularFile(relative) && Files.isExecutable(relative));
        LocalWebdriverProperties.BrowserBinaries binaries = new LocalWebdriverProperties.BrowserBinaries(relative, null,
                null);
        LocalWebdriverProperties properties = new LocalWebdriverProperties(null, Duration.ofSeconds(30), false,
                new LocalWebdriverProperties.Drivers(null, null, null), binaries);
        LocalDriverProvider provider = new LocalDriverProvider(Browser.CHROME, properties);

        ChromeOptions options = provider.chromeOptions(directory);

        Map<?, ?> chromeOptions = (Map<?, ?>) options.getCapability("goog:chromeOptions");
        assertThat(chromeOptions.get("binary")).isNull();
    }

    @Test
    @ExtendWith(OutputCaptureExtension.class)
    @DisplayName("A non-executable browser binary produces a warning")
    void shouldWarnForNonExecutableBrowserBinary(CapturedOutput output) throws IOException {
        Path nonExecutable = Files.createFile(directory.resolve("non-executable-browser"));
        nonExecutable.toFile()
                     .setExecutable(false);
        Assumptions.assumeFalse(Files.isExecutable(nonExecutable),
                "Filesystem does not represent a regular file without execution permission");
        LocalWebdriverProperties.BrowserBinaries binaries = new LocalWebdriverProperties.BrowserBinaries(null, null,
                nonExecutable);
        LocalWebdriverProperties properties = new LocalWebdriverProperties(null, Duration.ofSeconds(30), false,
                new LocalWebdriverProperties.Drivers(null, null, null), binaries);
        LocalDriverProvider provider = new LocalDriverProvider(Browser.FIREFOX, properties);

        provider.firefoxOptions(directory);

        assertThat(output).contains("Ignoring unusable FIREFOX browser binary path");
    }

    @Test
    @DisplayName("A non-executable browser binary is left unset")
    void shouldLeaveNonExecutableBrowserBinaryUnset() throws IOException {
        Path nonExecutable = Files.createFile(directory.resolve("non-executable-browser"));
        nonExecutable.toFile()
                     .setExecutable(false);
        Assumptions.assumeFalse(Files.isExecutable(nonExecutable));
        LocalWebdriverProperties.BrowserBinaries binaries = new LocalWebdriverProperties.BrowserBinaries(null, null,
                nonExecutable);
        LocalWebdriverProperties properties = new LocalWebdriverProperties(null, Duration.ofSeconds(30), false,
                new LocalWebdriverProperties.Drivers(null, null, null), binaries);
        LocalDriverProvider provider = new LocalDriverProvider(Browser.FIREFOX, properties);

        FirefoxOptions options = provider.firefoxOptions(directory);

        Map<?, ?> firefoxOptions = (Map<?, ?>) options.getCapability("moz:firefoxOptions");
        assertThat(firefoxOptions.get("binary")).isNull();
    }

    @Test
    @ExtendWith(OutputCaptureExtension.class)
    @DisplayName("An omitted browser binary produces no warning")
    void shouldNotWarnWhenBrowserBinaryIsOmitted(CapturedOutput output) {
        LocalWebdriverProperties.BrowserBinaries binaries = new LocalWebdriverProperties.BrowserBinaries(null, null,
                null);
        LocalWebdriverProperties properties = new LocalWebdriverProperties(null, Duration.ofSeconds(30), false,
                new LocalWebdriverProperties.Drivers(null, null, null), binaries);
        LocalDriverProvider provider = new LocalDriverProvider(Browser.EDGE, properties);

        provider.edgeOptions(directory);

        assertThat(output).doesNotContain("LocalDriverProvider");
    }

    @Test
    @DisplayName("An omitted browser binary is left unset")
    void shouldLeaveOmittedBrowserBinaryUnset() {
        LocalWebdriverProperties.BrowserBinaries binaries = new LocalWebdriverProperties.BrowserBinaries(null, null,
                null);
        LocalWebdriverProperties properties = new LocalWebdriverProperties(null, Duration.ofSeconds(30), false,
                new LocalWebdriverProperties.Drivers(null, null, null), binaries);
        LocalDriverProvider provider = new LocalDriverProvider(Browser.EDGE, properties);

        EdgeOptions options = provider.edgeOptions(directory);

        Map<?, ?> edgeOptions = (Map<?, ?>) options.getCapability("ms:edgeOptions");
        assertThat(edgeOptions.get("binary")).isNull();
    }
}
