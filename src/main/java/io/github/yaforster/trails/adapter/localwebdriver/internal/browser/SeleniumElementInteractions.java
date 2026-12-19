package io.github.yaforster.trails.adapter.localwebdriver.internal.browser;

import io.github.yaforster.trails.core.test.BrowserElementText;
import io.github.yaforster.trails.core.test.action.element.ElementValueSource;
import io.github.yaforster.trails.core.test.action.element.Locator;
import java.time.Duration;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import org.openqa.selenium.By;
import org.openqa.selenium.NoSuchElementException;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.Select;
import org.openqa.selenium.support.ui.WebDriverWait;

/** Finds current page elements and performs actions on their usable controls. */
final class SeleniumElementInteractions {

    private static final Duration LOOKUP_TIMEOUT = Duration.ofSeconds(5);
    private static final Duration LOOKUP_INTERVAL = Duration.ofMillis(100);
    private static final Set<String> NATIVE_CONTROL_TAGS = Set.of("button", "a", "input", "textarea", "select");
    private static final By CHILD_CONTROLS = By.cssSelector("button, a, input, textarea, select, [role='button']");
    private final WebDriver driver;

    SeleniumElementInteractions(WebDriver driver) {
        this.driver = driver;
    }

    boolean exists(Locator locator) {
        try {
            return elementWait().until(ignored -> findIfPresent(locator).isPresent());
        } catch (TimeoutException ignored) {
            return false;
        }
    }

    String click(Locator locator) {
        return withCurrentElement(locator, element -> {
            WebElement control = resolveUsableControl(element);
            return clickControl(control);
        });
    }

    String type(Locator locator, String value, boolean clearBeforeTyping, long delayAfterClearMillis) {
        return withCurrentElement(locator, element -> {
            WebElement control = resolveUsableControl(element);
            prepareInput(control, clearBeforeTyping, delayAfterClearMillis);
            return enterText(control, value);
        });
    }

    BrowserElementText readText(Locator locator) {
        return withCurrentElement(locator, element -> {
            String description = describeElement(element);
            String normalizedText = element.getText()
                                           .toLowerCase();
            return new BrowserElementText(description, normalizedText);
        });
    }

    String readValue(Locator locator, ElementValueSource source, String name) {
        return withCurrentElement(locator, element -> switch (source) {
            case ATTRIBUTE -> element.getAttribute(name);
            case CSS_VALUE -> element.getCssValue(name);
            case PROPERTY -> element.getDomProperty(name);
        });
    }

    String select(Locator locator, String label) {
        return withCurrentElement(locator, element -> selectVisibleOption(element, label));
    }

    Optional<WebElement> findIfPresent(Locator locator) {
        try {
            By selector = seleniumLocator(locator);
            WebElement element = driver.findElement(selector);
            return Optional.ofNullable(element);
        } catch (NoSuchElementException | StaleElementReferenceException ignored) {
            return Optional.empty();
        }
    }

    private String clickControl(WebElement control) {
        String description = describeElement(control);
        control.click();
        return description;
    }

    private void prepareInput(WebElement control, boolean clearBeforeTyping, long delayAfterClearMillis) {
        if (clearBeforeTyping) {
            control.clear();
            // Some pages react to clearing by updating the input. Respect the action's
            // configured pause before sending the replacement text.
            waitForInputToSettle(delayAfterClearMillis);
        }
    }

    private String enterText(WebElement control, String value) {
        String description = describeElement(control);
        control.sendKeys(value);
        return description;
    }

    private String selectVisibleOption(WebElement element, String label) {
        if ("select".equalsIgnoreCase(element.getTagName())) {
            Select select = new Select(element);
            select.selectByVisibleText(label);
            return describeElement(element);
        }
        AriaComboboxSelect combobox = new AriaComboboxSelect(driver);
        return combobox.select(element, label);
    }

    private <T> T withCurrentElement(Locator locator, Function<WebElement, T> action) {
        return elementWait().until(ignored -> {
            try {
                By selector = seleniumLocator(locator);
                WebElement element = driver.findElement(selector);
                return action.apply(element);
            } catch (StaleElementReferenceException exception) {
                // Pages can replace controls after we find them. In Selenium's wait callback,
                // null means "try again", so the next attempt finds the replacement control.
                return null;
            }
        });
    }

    private WebDriverWait elementWait() {
        WebDriverWait wait = new WebDriverWait(driver, LOOKUP_TIMEOUT);
        wait.pollingEvery(LOOKUP_INTERVAL);
        wait.ignoring(StaleElementReferenceException.class);
        return wait;
    }

    private By seleniumLocator(Locator locator) {
        return switch (locator.type()) {
            case CSS -> By.cssSelector(locator.locatorString());
            case XPATH -> By.xpath(locator.locatorString());
        };
    }

    private WebElement resolveUsableControl(WebElement element) {
        if (isUsable(element) && isNativeControl(element)) {
            return element;
        }
        return element.findElements(CHILD_CONTROLS)
                      .stream()
                      .filter(this::isUsable)
                      .findFirst()
                      .orElse(element);
    }

    private boolean isNativeControl(WebElement element) {
        String tagName = element.getTagName();
        return (tagName != null && NATIVE_CONTROL_TAGS.contains(tagName.toLowerCase(Locale.ROOT)))
                || "button".equalsIgnoreCase(element.getDomAttribute("role"));
    }

    private boolean isUsable(WebElement element) {
        try {
            return element.isDisplayed() && element.isEnabled();
        } catch (StaleElementReferenceException ignored) {
            return false;
        }
    }

    private String describeElement(WebElement element) {
        String tagName = element.getTagName();
        return tagName == null || tagName.isBlank() ? "Element" : tagName;
    }

    private void waitForInputToSettle(long delayMillis) {
        if (delayMillis <= 0) {
            return;
        }
        try {
            Thread.sleep(delayMillis);
        } catch (InterruptedException exception) {
            Thread.currentThread()
                  .interrupt();
            throw new IllegalStateException("Typing action was interrupted while waiting after clearing the input.",
                    exception);
        }
    }
}
