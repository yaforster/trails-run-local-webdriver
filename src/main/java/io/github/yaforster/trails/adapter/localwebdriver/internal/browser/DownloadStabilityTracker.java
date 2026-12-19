package io.github.yaforster.trails.adapter.localwebdriver.internal.browser;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

final class DownloadStabilityTracker {

    private static final int REQUIRED_STABLE_POLLS = 3;
    private static final int REQUIRED_EMPTY_POLLS = 3;
    private List<DownloadSnapshot> previous = Collections.emptyList();
    private int stablePolls;
    private int emptyPolls;

    Optional<List<DownloadSnapshot>> observeSnapshots(List<DownloadSnapshot> artifacts) {
        if (artifacts.stream()
                     .anyMatch(artifact -> DownloadFileNamePolicy.isDownloadInProgress(artifact.name()))) {
            previous = Collections.emptyList();
            stablePolls = 0;
            emptyPolls = 0;
            return Optional.empty();
        }
        if (artifacts.isEmpty()) {
            previous = Collections.emptyList();
            stablePolls = 0;
            emptyPolls++;
            return emptyPolls >= REQUIRED_EMPTY_POLLS ? Optional.of(List.of()) : Optional.empty();
        }
        emptyPolls = 0;
        // A listed file may still be growing. Accept it only after its name, size and
        // modification time stay unchanged across three consecutive observations.
        stablePolls = artifacts.equals(previous) ? stablePolls + 1 : 1;
        previous = artifacts;
        return stablePolls >= REQUIRED_STABLE_POLLS ? Optional.of(artifacts) : Optional.empty();
    }

}
