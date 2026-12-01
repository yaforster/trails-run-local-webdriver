package io.github.yaforster.trails.adapter.localwebdriver;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import io.github.yaforster.trails.sdk.autoconfigure.TrailsSdkAutoConfiguration;
import io.github.yaforster.trails.sdk.composition.AdapterId;
import io.github.yaforster.trails.sdk.composition.TrailsBrowserRegistration;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

class TrailsLocalWebdriverAutoConfigurationTest {

    @Test
    void shouldRegisterOneCompleteLocalBrowserCapability() {
        new ApplicationContextRunner().withConfiguration(
                AutoConfigurations.of(TrailsLocalWebdriverAutoConfiguration.class))
                                      .run(context -> {
                                          assertThat(context).hasNotFailed();
                                          assertThat(context).hasSingleBean(TrailsBrowserRegistration.class);
                                          assertThat(context.getBean(TrailsBrowserRegistration.class)
                                                            .adapterId()
                                                            .value()).isEqualTo("local-webdriver");
                                      });
    }

    @Test
    void shouldRejectAConfiguredDriverThatIsNotAnAbsoluteExecutablePath() {
        new ApplicationContextRunner().withConfiguration(
                AutoConfigurations.of(TrailsLocalWebdriverAutoConfiguration.class))
                                      .withPropertyValues(
                                              "trails.adapter.local-webdriver.drivers.chrome=relative-driver")
                                      .run(context -> {
                                          assertThat(context).hasFailed();
                                          assertThat(context.getStartupFailure()).hasRootCauseMessage(
                                                  "Configured local WebDriver executable must be an existing executable absolute path");
                                      });
    }

    @Test
    void shouldBindBrowserBinariesWithoutValidatingThemDuringStartup() {
        Path nonexistent = Path.of("missing-browser-binary")
                               .toAbsolutePath();
        new ApplicationContextRunner().withConfiguration(
                AutoConfigurations.of(TrailsLocalWebdriverAutoConfiguration.class))
                                      .withPropertyValues(
                                              "trails.adapter.local-webdriver.browser-binaries.chrome=" + nonexistent)
                                      .run(context -> {
                                          assertThat(context).hasNotFailed();
                                          assertThat(context.getBean(LocalWebdriverProperties.class)
                                                            .browserBinaries()
                                                            .chrome()).isEqualTo(nonexistent);
                                      });
    }

    @Test
    void shouldRejectAnotherBrowserRegistrationBeforeTrailsReadiness() {
        new ApplicationContextRunner().withConfiguration(
                AutoConfigurations.of(TrailsSdkAutoConfiguration.class, TrailsLocalWebdriverAutoConfiguration.class))
                                      .withUserConfiguration(OtherBrowserConfiguration.class)
                                      .run(context -> {
                                          assertThat(context).hasFailed();
                                          assertThat(context.getStartupFailure()).hasMessageContaining(
                                                  "exactly one browser registration is required, found 2");
                                      });
    }

    @Test
    void shouldRejectAPrimaryBrowserRegistrationInsteadOfSelectingIt() {
        new ApplicationContextRunner().withConfiguration(
                AutoConfigurations.of(TrailsSdkAutoConfiguration.class, TrailsLocalWebdriverAutoConfiguration.class))
                                      .withUserConfiguration(PrimaryBrowserConfiguration.class)
                                      .run(context -> {
                                          assertThat(context).hasFailed();
                                          assertThat(context.getStartupFailure()).hasMessageContaining(
                                                  "exactly one browser registration is required, found 2");
                                      });
    }

    @Configuration(proxyBeanMethods = false)
    static class OtherBrowserConfiguration {

        @Bean
        TrailsBrowserRegistration otherBrowserRegistration() {
            return new TrailsBrowserRegistration(new AdapterId("customer-browser"), definition -> {
                throw new UnsupportedOperationException("Registration fixture must never execute a test plan");
            });
        }
    }

    @Configuration(proxyBeanMethods = false)
    static class PrimaryBrowserConfiguration {

        @Bean
        @Primary
        TrailsBrowserRegistration primaryBrowserRegistration() {
            return new TrailsBrowserRegistration(new AdapterId("primary-browser"), definition -> {
                throw new UnsupportedOperationException("Registration fixture must never execute a test plan");
            });
        }

    }

}
