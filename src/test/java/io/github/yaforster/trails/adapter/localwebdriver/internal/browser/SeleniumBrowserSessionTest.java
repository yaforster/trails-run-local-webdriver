package io.github.yaforster.trails.adapter.localwebdriver.internal.browser;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.withSettings;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.inOrder;

import io.github.yaforster.trails.core.test.action.browser.ViewportCoordinates;
import io.github.yaforster.trails.core.test.action.element.Locator;
import io.github.yaforster.trails.core.test.action.element.LocatorType;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.nio.file.Path;
import java.nio.file.Files;
import io.github.yaforster.trails.core.test.FileData;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.StaleElementReferenceException;
import org.mockito.InOrder;
import org.openqa.selenium.interactions.Interactive;
import org.openqa.selenium.interactions.Sequence;

@SuppressWarnings("unchecked")
class SeleniumBrowserSessionTest {

    @TempDir
    Path downloadDirectory;

    @Test
    @DisplayName("Collect local downloads when driver has no managed download capability")
    void shouldCollectLocalDownloads_whenDriverHasNoManagedDownloadCapability() throws Exception {
        WebDriver driver = mock();
        Files.writeString(downloadDirectory.resolve("receipt.txt"), "Receipt");
        SeleniumBrowserSession session = SeleniumBrowserSession.withFileSystemDownloads(driver, 1000,
                downloadDirectory);

        assertThat(session.refreshDownloadedFiles()).extracting(FileData::fileName)
                                                    .containsExactly("receipt.txt");
    }

    @Test
    @DisplayName("Close browser before removing its session download directory")
    void shouldCloseBrowserBeforeRemovingItsSessionDownloadDirectory() throws Exception {
        WebDriver driver = mock();
        Path sessionDownloads = Files.createDirectory(downloadDirectory.resolve("browser-session"));
        Files.writeString(sessionDownloads.resolve("unexpected.txt"), "Unexpected");
        SeleniumBrowserSession session = SeleniumBrowserSession.withFileSystemDownloads(driver, 100, sessionDownloads);

        session.closeAndCleanUp();

        InOrder cleanup = inOrder(driver);
        cleanup.verify(driver)
               .quit();
        assertThat(sessionDownloads).doesNotExist();
    }

    @Test
    @DisplayName("Find replacement element when page replaces original before click")
    void shouldFindReplacementElement_whenPageReplacesOriginalBeforeClick() {
        WebDriver driver = mock();
        WebElement replacement = mock();
        when(driver.findElement(By.cssSelector("#save")))
                                                         .thenThrow(
                                                                 new StaleElementReferenceException("Page refreshed"))
                                                         .thenReturn(replacement);
        when(replacement.isDisplayed()).thenReturn(true);
        when(replacement.isEnabled()).thenReturn(true);
        when(replacement.getTagName()).thenReturn("button");

        SeleniumBrowserSession.withFileSystemDownloads(driver, 100, downloadDirectory)
                              .click(new Locator(LocatorType.CSS, "#save"));

        verify(replacement).click();
    }

    @Test
    @DisplayName("Clear input before typing when replacement is requested")
    void shouldClearInputBeforeTyping_whenReplacementIsRequested() {
        WebDriver driver = mock();
        WebElement input = mock();
        when(driver.findElement(By.cssSelector("#name"))).thenReturn(input);
        when(input.isDisplayed()).thenReturn(true);
        when(input.isEnabled()).thenReturn(true);
        when(input.getTagName()).thenReturn("input");

        SeleniumBrowserSession.withFileSystemDownloads(driver, 100, downloadDirectory)
                              .type(new Locator(LocatorType.CSS, "#name"), "Ada", true, 0);

        InOrder inputActions = inOrder(input);
        inputActions.verify(input)
                    .clear();
        inputActions.verify(input)
                    .sendKeys("Ada");
    }

    @Test
    @DisplayName("Coordinate clicks move, press and release the pointer")
    void shouldPerformPointerActionsForCoordinateClick() {
        WebDriver driver = mock(WebDriver.class, withSettings().extraInterfaces(Interactive.class));

        SeleniumBrowserSession.withFileSystemDownloads(driver, 100, downloadDirectory)
                              .click(new ViewportCoordinates(12, 34));

        ArgumentCaptor<Collection<Sequence>> sequences = ArgumentCaptor.forClass(Collection.class);
        verify((Interactive) driver).perform(sequences.capture());
        Map<String, Object> encoded = sequences.getValue()
                                               .iterator()
                                               .next()
                                               .encode();
        List<Map<String, Object>> actions = (List<Map<String, Object>>) encoded.get("actions");
        assertThat(actions).extracting(action -> action.get("type"))
                           .containsExactly("pointerMove", "pointerDown", "pointerUp");
    }

    @ParameterizedTest(name = "{0} is {1}")
    @CsvSource({"origin, viewport", "x, 12", "y, 34"})
    @DisplayName("Coordinate clicks use viewport coordinates")
    void shouldUseViewportCoordinatesForCoordinateClick(String coordinate, String expected) {
        WebDriver driver = mock(WebDriver.class, withSettings().extraInterfaces(Interactive.class));

        SeleniumBrowserSession.withFileSystemDownloads(driver, 100, downloadDirectory)
                              .click(new ViewportCoordinates(12, 34));

        ArgumentCaptor<Collection<Sequence>> sequences = ArgumentCaptor.forClass(Collection.class);
        verify((Interactive) driver).perform(sequences.capture());
        Map<String, Object> encoded = sequences.getValue()
                                               .iterator()
                                               .next()
                                               .encode();
        List<Map<String, Object>> actions = (List<Map<String, Object>>) encoded.get("actions");
        assertThat(actions.getFirst().get(coordinate).toString()).isEqualTo(expected);
    }

}
