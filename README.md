# Trails Local WebDriver Adapter

Runs Trails browser sessions locally with Chrome, Edge, or Firefox.

## Installation

Import `trails-bom` and add this dependency as your only browser adapter, alongside `trails-sdk` and one persistence adapter.

```xml
<dependency>
    <groupId>io.github.yaforster</groupId>
    <artifactId>trails-run-local-webdriver</artifactId>
</dependency>
```

## Configuration

All settings are optional. By default, Selenium Manager resolves the driver and Selenium discovers the browser.

```yaml
trails:
  adapter:
    local-webdriver:
      headless: true  # Run without a visible window; default: false
      file-download-timeout: 30s  # Maximum wait for downloads
      # browser-base-url: http://app:8080  # Optional replacement for loopback stage hosts
      drivers:  # Optional absolute driver executable paths
        chrome: C:/tools/chromedriver.exe
        edge: C:/tools/msedgedriver.exe
        firefox: C:/tools/geckodriver.exe
      browser-binaries:  # Optional browser executable paths
        chrome: C:/Program Files/Google/Chrome/Application/chrome.exe
        edge: C:/Program Files (x86)/Microsoft/Edge/Application/msedge.exe
        firefox: C:/Program Files/Mozilla Firefox/firefox.exe
```

Use absolute paths to executable files. An invalid `drivers` entry prevents startup. An unusable `browser-binaries`
entry logs a warning and falls back to browser discovery; omitting it uses discovery silently.
`browser-base-url` is optional and must be an absolute HTTP(S) URL. It replaces the origin of loopback stage URLs
while preserving their path, query and fragment. The default download timeout is 30 seconds.

In Linux containers, run Firefox and geckodriver as the same user. Ensure that the user's home and temporary
directory are writable and that the browser's system libraries are installed. Set the Firefox binary and driver
paths explicitly when they are outside `PATH`. GeckoDriver creates a temporary profile for each session.
Mozilla documents the profile location and `TMPDIR` in its [profile guide](https://firefox-source-docs.mozilla.org/testing/geckodriver/Profiles.html).
Playwright's Firefox is patched for Playwright; use a Mozilla Firefox release when diagnosing WebDriver compatibility.

Download checks poll every 100 ms. Three consecutive empty observations return an empty inventory early; files
must be stable across three observations, and browser partial downloads continue to wait up to the configured
`file-download-timeout`. A download that has not appeared during the empty window is reported as absent.

## Diagnosing slow runs

The SDK's `io.github.yaforster.trails.core.timing.ExecutionTiming` logger includes local browser shutdown and cleanup.
Set it to DEBUG for individual timings:

```yaml
logging:
  level:
    io.github.yaforster.trails.core.timing.ExecutionTiming: DEBUG
```

Local adapter logs emitted during execution inherit the SDK's MDC fields. Configure the wrapper's log pattern as shown
in the SDK README to display them.

An explicit wait of 0 ms still navigates to the stage URL and captures a screenshot. The recorded test-set
duration also includes browser startup and shutdown. Timing messages omit URLs and browser data.
