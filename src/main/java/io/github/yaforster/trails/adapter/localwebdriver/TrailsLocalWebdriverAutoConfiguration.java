package io.github.yaforster.trails.adapter.localwebdriver;

import io.github.yaforster.trails.app.services.CapabilityContribution;
import io.github.yaforster.trails.app.services.CapabilityContributor;
import io.github.yaforster.trails.app.services.WebdriverConfigurationFactory;
import io.github.yaforster.trails.core.CapabilityLabel;
import io.github.yaforster.trails.core.test.Browser;
import io.github.yaforster.trails.core.test.DriverProvider;
import io.github.yaforster.trails.sdk.composition.AdapterId;
import io.github.yaforster.trails.sdk.composition.TrailsBrowserRegistration;
import io.github.yaforster.trails.sdk.composition.TrailsComposition;
import java.util.List;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;

/**
 * Contributes the complete local WebDriver browser capability as one Trails registration.
 */
@AutoConfiguration
@EnableConfigurationProperties(LocalWebdriverProperties.class)
public class TrailsLocalWebdriverAutoConfiguration {

    /** Creates the local WebDriver auto-configuration. */
    public TrailsLocalWebdriverAutoConfiguration() {}

    @Bean
    DriverProvider localEdgeDriverProvider(LocalWebdriverProperties properties) {
        return new LocalDriverProvider(Browser.EDGE, properties);
    }

    @Bean
    DriverProvider localChromeDriverProvider(LocalWebdriverProperties properties) {
        return new LocalDriverProvider(Browser.CHROME, properties);
    }

    @Bean
    DriverProvider localFirefoxDriverProvider(LocalWebdriverProperties properties) {
        return new LocalDriverProvider(Browser.FIREFOX, properties);
    }

    @Bean
    WebdriverConfigurationFactory localWebdriverConfigurationFactory(ObjectProvider<TrailsComposition> composition,
            LocalWebdriverProperties properties, @Qualifier("localEdgeDriverProvider") DriverProvider edge,
            @Qualifier("localChromeDriverProvider") DriverProvider chrome,
            @Qualifier("localFirefoxDriverProvider") DriverProvider firefox) {
        return new LocalWebdriverConfigurationFactory(composition, properties, edge, chrome, firefox);
    }

    @Bean
    TrailsBrowserRegistration trailsLocalWebdriverBrowserRegistration(
            @Qualifier("localWebdriverConfigurationFactory") WebdriverConfigurationFactory factory) {
        return new TrailsBrowserRegistration(new AdapterId("local-webdriver"), factory);
    }

    @Bean
    CapabilityContributor localWebdriverFileDownloadCapabilityContributor(LocalWebdriverProperties properties) {
        return () -> List.of(new CapabilityContribution(CapabilityLabel.FILE_DOWNLOAD_TIMEOUT_MILLIS,
                String.valueOf(properties.fileDownloadTimeoutMillis())));
    }

}
