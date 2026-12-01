package io.github.yaforster.trails.adapter.localwebdriver.internal.browser;

import org.openqa.selenium.By;
import org.openqa.selenium.NoSuchElementException;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;
import java.util.Optional;

final class AriaComboboxSelect {

    private static final By OPTION = By.cssSelector("[role='option']");
    private final WebDriver driver;

    AriaComboboxSelect(WebDriver driver) {
        this.driver = driver;
    }

    String select(WebElement element, String label) {
        requireCombobox(element);
        element.click();
        selectVisibleOption(label);
        return element.getTagName();
    }

    private void requireCombobox(WebElement element) {
        if (!"combobox".equalsIgnoreCase(element.getDomAttribute("role"))) {
            throw new NoSuchElementException("No supported select control found for element: " + element.getTagName());
        }
    }

    private void selectVisibleOption(String label) {
        try {
            new WebDriverWait(driver, Duration.ofSeconds(5)).until(ignored -> selectOptionIfVisible(label));
        } catch (TimeoutException exception) {
            throw new NoSuchElementException("No option with label '" + label + "' was found.", exception);
        }
    }

    private boolean selectOptionIfVisible(String label) {
        Optional<WebElement> matchingOption = driver.findElements(OPTION)
                                                    .stream()
                                                    .filter(option -> option.isDisplayed()
                                                            && label.equals(option.getText()))
                                                    .findFirst();
        if (matchingOption.isEmpty()) {
            return false;
        }
        matchingOption.get()
                      .click();
        return true;
    }

}
