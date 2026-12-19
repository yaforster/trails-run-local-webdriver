package io.github.yaforster.trails.adapter.localwebdriver.internal.execution;

import io.github.yaforster.trails.core.test.BrowserExecution;
import io.github.yaforster.trails.core.test.BrowserSession;
import io.github.yaforster.trails.core.test.action.document.DocumentExecution;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;
import org.openqa.selenium.WebDriver;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Creates a complete Trails browser execution and reliably closes a partially initialized session.
 */
public final class BrowserExecutionFactory {

    private static final Logger LOGGER = LoggerFactory.getLogger(BrowserExecutionFactory.class);

    private BrowserExecutionFactory() {}

    /**
     * Initializes a complete browser execution with an adapter-selected download implementation.
     *
     * @param sessionDescription
     *            safe browser/session description for diagnostics
     * @param driverFactory
     *            creates the underlying Selenium session
     * @param initializer
     *            applies browser-specific post-creation configuration
     * @param browserSessionFactory
     *            adapts the driver to the complete browser port
     * @param documents
     *            document executor associated with the browser session
     * @return a complete execution, or empty if initialization failed
     */
    public static Optional<BrowserExecution> createWithBrowserSessionFactory(String sessionDescription,
            Supplier<? extends WebDriver> driverFactory, Consumer<? super WebDriver> initializer,
            Function<? super WebDriver, ? extends BrowserSession> browserSessionFactory, DocumentExecution documents) {
        Objects.requireNonNull(sessionDescription, "Session description is required");
        Objects.requireNonNull(driverFactory, "WebDriver factory is required");
        Objects.requireNonNull(initializer, "WebDriver initializer is required");
        Objects.requireNonNull(browserSessionFactory, "Browser session factory is required");
        Objects.requireNonNull(documents, "Document execution is required");
        try {
            WebDriver driver = Objects.requireNonNull(driverFactory.get(), "WebDriver factory returned no driver");
            BrowserExecution execution = initializeExecution(driver, initializer, browserSessionFactory, documents);
            return Optional.of(execution);
        } catch (RuntimeException exception) {
            String failureType = exception.getClass()
                                          .getSimpleName();
            LOGGER.warn("{} WebDriver session initialization failed: {}", sessionDescription, failureType);
            return Optional.empty();
        }
    }

    private static BrowserExecution initializeExecution(WebDriver driver, Consumer<? super WebDriver> initializer,
            Function<? super WebDriver, ? extends BrowserSession> browserSessionFactory, DocumentExecution documents) {
        try {
            initializer.accept(driver);
            BrowserSession browser = Objects.requireNonNull(browserSessionFactory.apply(driver),
                    "Browser session factory returned no browser session");
            return new BrowserExecution(browser, documents);
        } catch (RuntimeException initializationFailure) {
            closeIncompleteSession(driver, initializationFailure);
            throw initializationFailure;
        }
    }

    private static void closeIncompleteSession(WebDriver driver, RuntimeException initializationFailure) {
        try {
            driver.quit();
        } catch (RuntimeException cleanupFailure) {
            // Keep the original reason for failure, while retaining cleanup diagnostics.
            initializationFailure.addSuppressed(cleanupFailure);
        }
    }

}
