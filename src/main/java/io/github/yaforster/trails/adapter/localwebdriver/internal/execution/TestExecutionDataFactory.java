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
        TestPlan plan = requireExecutablePlan(definition.testPlanID());
        URL applicationUrl = resolveBrowserStageUrl(plan.getApplicationID(), plan.getStageID());
        List<WebDriverData> webDrivers = configureRequestedBrowsers(definition.browsersToTest(), applicationUrl);
        return new TestExecutionData(webDrivers, plan.getActions(), plan.getApplicationID(), plan.getStageID(),
                plan.getId(), plan.getLabel());
    }

    private List<WebDriverData> configureRequestedBrowsers(List<Browser> browsers, URL applicationUrl) {
        return browsers.stream()
                       .map(browser -> new WebDriverData(drivers.get(browser), applicationUrl, browser))
                       .toList();
    }

    private TestPlan requireExecutablePlan(Long testPlanId) {
        return testPlans.getExecutableTestPlan(testPlanId)
                        .orElseThrow(() -> new EntityMissingException(
                                "Test plan with id " + testPlanId + " could not be found."));
    }

    private URL resolveBrowserStageUrl(Long applicationId, Long stageId) {
        PersistedStage stage = stages.getStage(new StageDatabaseService.StageDetails(applicationId, stageId, true))
                                     .orElseThrow(() -> new EntityMissingException(
                                             "Stage with id " + stageId + " could not be found."));
        URI browserUri = replaceLoopbackOrigin(URI.create(stage.url()));
        return toStageUrl(browserUri);
    }

    private URI replaceLoopbackOrigin(URI stageUri) {
        if (browserBaseUri.isEmpty() || !isLoopback(stageUri)) {
            return stageUri;
        }
        URI base = browserBaseUri.get();
        // A remote browser's localhost points to its own machine. Replace only the
        // origin and preserve encoded path, query and fragment from the persisted URL.
        String path = stageUri.getRawPath() == null ? "" : stageUri.getRawPath();
        String query = stageUri.getRawQuery() == null ? "" : "?" + stageUri.getRawQuery();
        String fragment = stageUri.getRawFragment() == null ? "" : "#" + stageUri.getRawFragment();
        return URI.create(base.getScheme() + "://" + base.getAuthority())
                  .resolve(path + query + fragment);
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
