package io.github.yaforster.trails.adapter.localwebdriver.internal.browser;

import io.github.yaforster.trails.core.test.FileData;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.support.ui.FluentWait;

/** Collects stable downloads written to a session-owned local browser directory. */
final class FileSystemDownloadStore {

    private final Path directory;
    private final int timeoutMillis;
    private final DownloadStabilityTracker tracker = new DownloadStabilityTracker();

    FileSystemDownloadStore(Path directory, int timeoutMillis) {
        this.directory = directory;
        this.timeoutMillis = timeoutMillis;
    }

    public List<FileData> downloadedFiles() {
        try {
            List<DownloadSnapshot> files = waitForStableDownloads();
            return files.stream()
                        .map(this::readDownloadIfAvailable)
                        .flatMap(Optional::stream)
                        .toList();
        } catch (TimeoutException ignored) {
            return Collections.emptyList();
        }
    }

    public void clear() {
        try (Stream<Path> files = Files.list(directory)) {
            files.forEach(this::deleteDownload);
            Files.deleteIfExists(directory);
        } catch (IOException exception) {
            throw new IllegalStateException("Could not clear the local browser download directory.", exception);
        }
    }

    private List<DownloadSnapshot> waitForStableDownloads() {
        // null tells Selenium to keep waiting, rather than accept an unfinished download.
        return new FluentWait<>(directory).withTimeout(Duration.ofMillis(timeoutMillis))
                                          .pollingEvery(Duration.ofMillis(100))
                                          .until(ignored -> tracker.observeSnapshots(inspectDownloads())
                                                                   .orElse(null));
    }

    private List<DownloadSnapshot> inspectDownloads() {
        try (Stream<Path> files = Files.list(directory)) {
            return files.filter(Files::isRegularFile)
                        .map(this::inspectDownload)
                        .filter(snapshot -> !DownloadFileNamePolicy.isBrowserTemporary(snapshot.name()))
                        .sorted(Comparator.comparing(DownloadSnapshot::name))
                        .toList();
        } catch (IOException exception) {
            throw new IllegalStateException("Could not inspect the local browser download directory.", exception);
        }
    }

    private DownloadSnapshot inspectDownload(Path file) {
        try {
            return new DownloadSnapshot(file.getFileName()
                                            .toString(),
                    Files.size(file), Files.getLastModifiedTime(file)
                                           .toMillis());
        } catch (IOException exception) {
            throw new IllegalStateException("Could not inspect a local browser download.", exception);
        }
    }

    private Optional<FileData> readDownloadIfAvailable(DownloadSnapshot snapshot) {
        Path file = directory.resolve(snapshot.name())
                             .normalize();
        if (!file.getParent()
                 .equals(directory)) {
            return Optional.empty();
        }
        try {
            return Optional.of(new FileData(Files.readAllBytes(file), snapshot.name()));
        } catch (IOException exception) {
            return Optional.empty();
        }
    }

    private void deleteDownload(Path file) {
        try {
            Files.deleteIfExists(file);
        } catch (IOException exception) {
            throw new IllegalStateException("Could not clear a local browser download.", exception);
        }
    }

}
