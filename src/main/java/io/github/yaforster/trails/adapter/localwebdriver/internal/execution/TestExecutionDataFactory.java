package io.github.yaforster.trails.adapter.localwebdriver.internal.execution;

import io.github.yaforster.trails.app.services.StageDatabaseService;
import io.github.yaforster.trails.app.services.TestPlanDatabaseService;
import io.github.yaforster.trails.core.EntityMissingException;
import io.github.yaforster.trails.core.data.TestPlan;
import io.github.yaforster.trails.core.persisted.PersistedStage;
import io.github.yaforster.trails.core.test.Browser;
import io.github.yaforster.trails.core.test.DriverProvider;
import io.github.yaforster.trails.core.test.TestExecutionData;
import io.github.yaforster.trails.core.test.TestPlanRunDefinition;
import io.github.yaforster.trails.core.test.WebDriverData;
import java.net.MalformedURLException;
import java.net.URI;
import java.net.URL;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Builds complete execution input and rewrites loopback stages for remote browser networks when configured.
 */
public final class TestExecutionDataFactory {

    private final TestPlanDatabaseService testPlans;
    private final StageDatabaseService stages;
    private final Optional<URI> browserBaseUri;
    private final Map<Browser, DriverProvider> drivers;

    /**
     * Creates an execution-data factory backed by the already selected persistence ports.
     *
     * @param testPlans
     *            executable test-plan port
     * @param stages
     *            stage lookup port
     * @param browserBaseUri
     *            optional browser-network base URI for loopback stage URLs
     * @param edge
     *            Edge driver provider
     * @param chrome
     *            Chrome driver provider
     * @param firefox
     *            Firefox driver provider
     */
    public TestExecutionDataFactory(TestPlanDatabaseService testPlans, StageDatabaseService stages,
            Optional<URI> browserBaseUri, DriverProvider edge, DriverProvider chrome, DriverProvider firefox) {
        this.testPlans = Objects.requireNonNull(testPlans, "Test plan database service is required");
        this.stages = Objects.requireNonNull(stages, "Stage database service is required");
        this.browserBaseUri = Objects.requireNonNull(browserBaseUri, "Browser base URI is required");
        this.drivers = registerBrowserProviders(edge, chrome, firefox);
    }

    /**
     * Resolves an executable plan, its stage, and each requested browser driver.
     *
     * @param definition
     *            requested plan and browsers
     * @return complete input for the SDK execution host
     */
    public TestExecutionData executionData(TestPlanRunDefinition definition) {
        Objects.requireNonNull(definition, "Test plan run definition is required");
        Long requestedPlanId = definition.testPlanID();
        TestPlan plan = requireExecutablePlan(requestedPlanId);
        Long applicationId = plan.getApplicationID();
        Long stageId = plan.getStageID();
        URL applicationUrl = resolveBrowserStageUrl(applicationId, stageId);
        List<Browser> requestedBrowsers = definition.browsersToTest();
        List<WebDriverData> webDrivers = configureRequestedBrowsers(requestedBrowsers, applicationUrl);
        var actions = plan.getActions();
        Long planId = plan.getId();
        String planLabel = plan.getLabel();
        return new TestExecutionData(webDrivers, actions, applicationId, stageId, planId, planLabel);
    }

    private List<WebDriverData> configureRequestedBrowsers(List<Browser> browsers, URL applicationUrl) {
        return browsers.stream()
                       .map(browser -> {
                           DriverProvider provider = drivers.get(browser);
                           return new WebDriverData(provider, applicationUrl, browser);
                       })
                       .toList();
    }

    private TestPlan requireExecutablePlan(Long testPlanId) {
        return testPlans.getExecutableTestPlan(testPlanId)
                        .orElseThrow(() -> new EntityMissingException(
                                "Test plan with id " + testPlanId + " could not be found."));
    }

    private URL resolveBrowserStageUrl(Long applicationId, Long stageId) {
        StageDatabaseService.StageDetails details = new StageDatabaseService.StageDetails(applicationId, stageId, true);
        PersistedStage stage = stages.getStage(details)
                                     .orElseThrow(() -> new EntityMissingException(
                                             "Stage with id " + stageId + " could not be found."));
        String stageUrl = stage.url();
        URI stageUri = URI.create(stageUrl);
        URI browserUri = replaceLoopbackOrigin(stageUri);
        return toStageUrl(browserUri);
    }

    private URI replaceLoopbackOrigin(URI stageUri) {
        if (browserBaseUri.isEmpty() || !isLoopback(stageUri)) {
            return stageUri;
        }
        URI base = browserBaseUri.get();
        // A remote browser's localhost points to its own machine. Replace only the
        // origin and preserve encoded path, query and fragment from the persisted URL.
        String path = Optional.ofNullable(stageUri.getRawPath())
                              .orElse("");
        String query = Optional.ofNullable(stageUri.getRawQuery())
                               .map(value -> "?" + value)
                               .orElse("");
        String fragment = Optional.ofNullable(stageUri.getRawFragment())
                                  .map(value -> "#" + value)
                                  .orElse("");
        String origin = base.getScheme() + "://" + base.getAuthority();
        String location = path + query + fragment;
        URI browserOrigin = URI.create(origin);
        return browserOrigin.resolve(location);
    }

    private boolean isLoopback(URI uri) {
        String host = uri.getHost();
        return "localhost".equalsIgnoreCase(host) || "127.0.0.1".equals(host) || "::1".equals(host);
    }

    private URL toStageUrl(URI uri) {
        try {
            return uri.toURL();
        } catch (MalformedURLException exception) {
            throw new IllegalArgumentException("The persisted stage URL is invalid.", exception);
        }
    }

    private Map<Browser, DriverProvider> registerBrowserProviders(DriverProvider edge, DriverProvider chrome,
            DriverProvider firefox) {
        EnumMap<Browser, DriverProvider> configured = new EnumMap<>(Browser.class);
        configured.put(Browser.EDGE, Objects.requireNonNull(edge, "Edge driver provider is required"));
        configured.put(Browser.CHROME, Objects.requireNonNull(chrome, "Chrome driver provider is required"));
        configured.put(Browser.FIREFOX, Objects.requireNonNull(firefox, "Firefox driver provider is required"));
        return Map.copyOf(configured);
    }

}
