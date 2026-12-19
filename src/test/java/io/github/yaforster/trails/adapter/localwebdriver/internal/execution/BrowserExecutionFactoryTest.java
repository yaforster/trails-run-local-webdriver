package io.github.yaforster.trails.adapter.localwebdriver.internal.execution;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.doThrow;

import io.github.yaforster.trails.adapter.localwebdriver.internal.document.PdfBoxDocumentExecution;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.WebDriver;

class BrowserExecutionFactoryTest {

    @Test
    @DisplayName("Keep initialization failure when closing the partial session also fails")
    void shouldKeepInitializationFailure_whenClosingThePartialSessionAlsoFails() {
        WebDriver driver = mock();
        RuntimeException initializationFailure = new IllegalStateException("Initialization failed");
        RuntimeException cleanupFailure = new IllegalStateException("Browser disconnected");
        doThrow(cleanupFailure).when(driver)
                               .quit();

        BrowserExecutionFactory.createWithBrowserSessionFactory("Local Chrome", () -> driver, ignored -> {
            throw initializationFailure;
        }, ignored -> mock(), new PdfBoxDocumentExecution());

        assertThat(initializationFailure.getSuppressed()).containsExactly(cleanupFailure);
    }

    @Test
    @DisplayName("Return no execution when browser adaptation fails")
    void shouldReturnNoExecutionWhenBrowserAdaptationFails() {
        WebDriver driver = mock();

        Optional<?> execution = BrowserExecutionFactory.createWithBrowserSessionFactory("Local Chrome", () -> driver,
                ignored -> {
                }, ignored -> {
                    throw new IllegalStateException("Session adaptation failed");
                }, new PdfBoxDocumentExecution());

        assertThat(execution).isEmpty();
    }

    @Test
    @DisplayName("Close the driver when browser adaptation fails")
    void shouldCloseDriverWhenBrowserAdaptationFails() {
        WebDriver driver = mock();

        BrowserExecutionFactory.createWithBrowserSessionFactory("Local Chrome", () -> driver, ignored -> {
        }, ignored -> {
            throw new IllegalStateException("Session adaptation failed");
        }, new PdfBoxDocumentExecution());

        verify(driver).quit();
    }

}
