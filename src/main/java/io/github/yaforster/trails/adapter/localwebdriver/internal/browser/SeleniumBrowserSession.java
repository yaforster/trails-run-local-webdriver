package io.github.yaforster.trails.adapter.localwebdriver.internal.browser;

import io.github.yaforster.trails.core.timing.ExecutionTiming;
import io.github.yaforster.trails.core.timing.TimedOperation;
import io.github.yaforster.trails.core.test.BrowserElementText;
import io.github.yaforster.trails.core.test.BrowserSession;
import io.github.yaforster.trails.core.test.FileData;
import io.github.yaforster.trails.core.test.action.browser.viewport.ViewportMove;
import io.github.yaforster.trails.core.test.action.browser.viewport.ViewportMoveDirection;
import io.github.yaforster.trails.core.test.action.browser.viewport.ViewportMoveUnit;
import io.github.yaforster.trails.core.test.action.browser.ViewportCoordinates;
import io.github.yaforster.trails.core.test.action.browser.viewport.ViewportDimensions;
import io.github.yaforster.trails.core.test.action.browser.viewport.ViewportResizeOutcome;
import io.github.yaforster.trails.core.test.action.element.ElementValueSource;
import io.github.yaforster.trails.core.test.action.element.Locator;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.interactions.PointerInput;
import org.openqa.selenium.interactions.Interactive;
import org.openqa.selenium.interactions.Sequence;

import java.time.Duration;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

/**
 * Adapts a local Selenium session and its filesystem downloads to the Trails browser port.
 */
public class SeleniumBrowserSession implements BrowserSession {

    private static final String SCROLL_TO_ELEMENT = """
            var viewPortHeight = Math.max(document.documentElement.clientHeight, window.innerHeight || 0);
            var elementTop = arguments[0].getBoundingClientRect().top;
            window.scrollBy(0, elementTop-(viewPortHeight/2));
            """;
    private static final String RENDER_HTML = """
            const proofDocument = new DOMParser().parseFromString(arguments[0], 'text/html');
            const headNodes = Array.from(proofDocument.head.childNodes).map(node => document.importNode(node, true));
            const bodyNodes = Array.from(proofDocument.body.childNodes).map(node => document.importNode(node, true));
            document.documentElement.lang = proofDocument.documentElement.lang;
            document.head.replaceChildren(...headNodes);
            document.body.replaceChildren(...bodyNodes);
            const proofImage = document.querySelector('main img');
            window.scrollTo(0, (proofImage ? proofImage.offsetTop : 0) + arguments[1]);
            """;
    private final WebDriver driver;
    private final FileSystemDownloadStore downloads;
    private final SeleniumViewportOperations viewportOperations;
    private final SeleniumElementInteractions elements;

    /**
     * Creates a browser session that collects downloads from its own local directory.
     *
     * @param driver
     *            browser session that writes downloads to the supplied directory
     * @param downloadTimeoutMillis
     *            positive upper bound for waiting on stable downloads
     * @param downloadDirectory
     *            session-owned directory written by the local browser
     * @return browser session backed by filesystem downloads
     */
    public static SeleniumBrowserSession withFileSystemDownloads(WebDriver driver, int downloadTimeoutMillis,
            Path downloadDirectory) {
        return new SeleniumBrowserSession(driver,
                new FileSystemDownloadStore(downloadDirectory, downloadTimeoutMillis));
    }

    private SeleniumBrowserSession(WebDriver driver, FileSystemDownloadStore downloads) {
        this.driver = driver;
        this.downloads = downloads;
        this.viewportOperations = new SeleniumViewportOperations(driver);
        this.elements = new SeleniumElementInteractions(driver);
    }

    @Override
    public void open(String url) {
        driver.navigate()
              .to(url);
    }

    @Override
    public String captureScreenshot() {
        return ((TakesScreenshot) driver).getScreenshotAs(OutputType.BASE64);
    }

    @Override
    public String captureScreenshot(Locator locator) {
        centerElementIfPresent(locator);
        return captureScreenshot();
    }

    private void centerElementIfPresent(Locator locator) {
        try {
            elements.findIfPresent(locator)
                    .ifPresent(element -> javascript().executeScript(SCROLL_TO_ELEMENT, element));
        } catch (StaleElementReferenceException ignored) {
            // A disappearing element must not prevent a screenshot of the remaining page.
        }
    }

    @Override
    public boolean elementExists(Locator locator) {
        return elements.exists(locator);
    }

    @Override
    public String click(Locator locator) {
        return elements.click(locator);
    }

    @Override
    public void click(ViewportCoordinates coordinates) {
        ((Interactive) driver).perform(List.of(coordinateClick(coordinates)));
    }

    private Sequence coordinateClick(ViewportCoordinates coordinates) {
        PointerInput pointer = new PointerInput(PointerInput.Kind.MOUSE, "coordinate-click");
        // Selenium describes a real mouse click as movement, press, then release.
        // Viewport origin keeps the coordinates relative to the visible page, not an element.
        return new Sequence(pointer, 0)
                                       .addAction(
                                               pointer.createPointerMove(Duration.ZERO, PointerInput.Origin.viewport(),
                                                       coordinates.xCoordinate(), coordinates.yCoordinate()))
                                       .addAction(pointer.createPointerDown(PointerInput.MouseButton.LEFT.asArg()))
                                       .addAction(pointer.createPointerUp(PointerInput.MouseButton.LEFT.asArg()));
    }

    @Override
    public ViewportResizeOutcome resizeViewport(ViewportDimensions dimensions) {
        return viewportOperations.resize(dimensions);
    }

    @Override
    public String type(Locator locator, String value, boolean clearBeforeTyping, long delayAfterClearMillis) {
        return elements.type(locator, value, clearBeforeTyping, delayAfterClearMillis);
    }

    @Override
    public BrowserElementText readText(Locator locator) {
        return elements.readText(locator);
    }

    @Override
    public String readValue(Locator locator, ElementValueSource valueSource, String valueName) {
        return elements.readValue(locator, valueSource, valueName);
    }

    @Override
    public String select(Locator locator, String label) {
        return elements.select(locator, label);
    }

    @Override
    public Optional<String> cookieValue(String name) {
        return Optional.ofNullable(driver.manage()
                                         .getCookieNamed(name))
                       .map(cookie -> cookie.getValue());
    }

    @Override
    public String localStorageValue(String key) {
        return (String) javascript().executeScript("return window.localStorage.getItem(arguments[0]);", key);
    }

    @Override
    public String sessionStorageValue(String key) {
        return (String) javascript().executeScript("return window.sessionStorage.getItem(arguments[0]);", key);
    }

    @Override
    public void moveViewport(ViewportMove movement, ViewportMoveDirection direction, double amount,
            ViewportMoveUnit unit) {
        viewportOperations.move(movement, direction, amount, unit);
    }

    @Override
    public void renderHtml(String html, int scrollTop) {
        // Display the generated document proof in the current browser tab. Its text
        // position is relative to the page image, so the script also includes the
        // space taken by the proof header before scrolling to the match.
        javascript().executeScript(RENDER_HTML, html, scrollTop);
    }

    @Override
    public List<FileData> refreshDownloadedFiles() {
        return downloads.downloadedFiles();
    }

    @Override
    public void clearDownloadedFiles() {
        downloads.clear();
    }

    @Override
    public void close() {
        ExecutionTiming.measure(TimedOperation.BROWSER_QUIT, driver::quit);
    }

    @Override
    public void closeAndCleanUp() {
        RuntimeException closeFailure = null;
        try {
            close();
        } catch (RuntimeException exception) {
            closeFailure = exception;
        }
        try {
            ExecutionTiming.measure(TimedOperation.DOWNLOAD_CLEANUP, this::clearDownloadedFiles);
        } catch (RuntimeException cleanupFailure) {
            if (closeFailure != null) {
                closeFailure.addSuppressed(cleanupFailure);
            } else {
                throw cleanupFailure;
            }
        }
        if (closeFailure != null) {
            throw closeFailure;
        }
    }

    private JavascriptExecutor javascript() {
        return (JavascriptExecutor) driver;
    }

}
