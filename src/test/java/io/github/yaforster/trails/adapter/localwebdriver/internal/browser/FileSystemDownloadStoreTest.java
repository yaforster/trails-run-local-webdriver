package io.github.yaforster.trails.adapter.localwebdriver.internal.browser;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.yaforster.trails.core.test.FileData;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.io.TempDir;

class FileSystemDownloadStoreTest {

    @TempDir
    Path temporaryDirectory;

    @Test
    void shouldReturnNoFiles_whenNoDownloadArrivesBeforeTimeout() {
        FileSystemDownloadStore downloads = new FileSystemDownloadStore(temporaryDirectory, 1);

        assertThat(downloads.downloadedFiles()).isEmpty();
    }

    @Test
    void shouldReturnEmptyInventory_beforeTheDownloadTimeout() {
        FileSystemDownloadStore downloads = new FileSystemDownloadStore(temporaryDirectory, 8_000);

        Assertions.assertTimeout(Duration.ofSeconds(5), () -> assertThat(downloads.downloadedFiles()).isEmpty());
    }

    @Test
    void shouldCollectStableFilesAndClearTheSessionDirectory() throws Exception {
        Path artifact = temporaryDirectory.resolve("verification-artifact.txt");
        Files.writeString(artifact, "downloaded fixture", StandardCharsets.UTF_8);
        FileSystemDownloadStore downloads = new FileSystemDownloadStore(temporaryDirectory, 500);

        List<FileData> downloadedFiles = downloads.downloadedFiles();
        assertThat(downloadedFiles).hasSize(1);
        assertThat(downloadedFiles.getFirst()
                                  .fileName()).isEqualTo("verification-artifact.txt");
        assertThat(downloadedFiles.getFirst()
                                  .content()).isEqualTo("downloaded fixture".getBytes(StandardCharsets.UTF_8));

        downloads.clear();

        assertThat(temporaryDirectory).doesNotExist();
    }

}
