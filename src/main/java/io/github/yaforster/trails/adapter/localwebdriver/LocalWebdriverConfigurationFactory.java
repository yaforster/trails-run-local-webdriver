package io.github.yaforster.trails.adapter.localwebdriver;

import io.github.yaforster.trails.adapter.localwebdriver.internal.execution.TestExecutionDataFactory;
import io.github.yaforster.trails.app.services.WebdriverConfigurationFactory;
import io.github.yaforster.trails.core.test.DriverProvider;
import io.github.yaforster.trails.core.test.TestExecutionData;
import io.github.yaforster.trails.core.test.TestPlanRunDefinition;
import io.github.yaforster.trails.sdk.composition.TrailsComposition;
import java.util.Objects;
import java.util.Optional;
import org.springframework.beans.factory.ObjectProvider;

/**
 * Resolves persistence ports from the validated composition when a local execution is requested.
 */
final class LocalWebdriverConfigurationFactory implements WebdriverConfigurationFactory {

    private final ObjectProvider<TrailsComposition> composition;
    private final LocalWebdriverProperties properties;
    private final DriverProvider edge;
    private final DriverProvider chrome;
    private final DriverProvider firefox;

    LocalWebdriverConfigurationFactory(ObjectProvider<TrailsComposition> composition,
            LocalWebdriverProperties properties, DriverProvider edge, DriverProvider chrome, DriverProvider firefox) {
        this.composition = Objects.requireNonNull(composition, "Trails composition provider is required");
        this.properties = Objects.requireNonNull(properties, "Local WebDriver properties are required");
        this.edge = Objects.requireNonNull(edge, "Edge driver provider is required");
        this.chrome = Objects.requireNonNull(chrome, "Chrome driver provider is required");
        this.firefox = Objects.requireNonNull(firefox, "Firefox driver provider is required");
    }

    @Override
    public TestExecutionData getTestExecutionData(TestPlanRunDefinition definition) {
        TrailsComposition readyComposition = composition.getObject();
        return new TestExecutionDataFactory(readyComposition.persistence()
                                                            .ports()
                                                            .testPlanDatabaseService(),
                readyComposition.persistence()
                                .ports()
                                .stageDatabaseService(),
                Optional.ofNullable(properties.browserBaseUrl()), edge, chrome, firefox).executionData(definition);
    }

}
