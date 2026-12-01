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
      headless: true  # default: false
      file-download-timeout: 30s
      # browser-base-url: http://app:8080  # replaces loopback stage hosts
      drivers:
        chrome: C:/tools/chromedriver.exe
        edge: C:/tools/msedgedriver.exe
        firefox: C:/tools/geckodriver.exe
      browser-binaries:
        chrome: C:/Program Files/Google/Chrome/Application/chrome.exe
        edge: C:/Program Files (x86)/Microsoft/Edge/Application/msedge.exe
        firefox: C:/Program Files/Mozilla Firefox/firefox.exe
```

Use absolute paths to executable files. An invalid `drivers` entry prevents startup. An unusable `browser-binaries`
entry logs a warning and falls back to browser discovery; omitting it uses discovery silently.
