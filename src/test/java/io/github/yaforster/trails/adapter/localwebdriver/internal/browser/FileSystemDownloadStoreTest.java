package io.github.yaforster.trails.adapter.localwebdriver.internal.browser;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.yaforster.trails.core.test.FileData;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.io.TempDir;

class FileSystemDownloadStoreTest {

    @TempDir
    Path temporaryDirectory;

    @Test
    @DisplayName("Return no files when no download arrives before timeout")
    void shouldReturnNoFiles_whenNoDownloadArrivesBeforeTimeout() {
        FileSystemDownloadStore downloads = new FileSystemDownloadStore(temporaryDirectory, 1);

        assertThat(downloads.downloadedFiles()).isEmpty();
    }

    @Test
    @DisplayName("Return empty inventory before the download timeout")
    void shouldReturnEmptyInventory_beforeTheDownloadTimeout() {
        FileSystemDownloadStore downloads = new FileSystemDownloadStore(temporaryDirectory, 8_000);

        Assertions.assertTimeout(Duration.ofSeconds(5), () -> assertThat(downloads.downloadedFiles()).isEmpty());
    }

    @Test
    @DisplayName("Collect the stable download filename")
    void shouldCollectStableDownloadFilename() throws Exception {
        Path artifact = temporaryDirectory.resolve("verification-artifact.txt");
        Files.writeString(artifact, "downloaded fixture", StandardCharsets.UTF_8);
        FileSystemDownloadStore downloads = new FileSystemDownloadStore(temporaryDirectory, 500);

        List<FileData> downloadedFiles = downloads.downloadedFiles();
        assertThat(downloadedFiles).extracting(FileData::fileName)
                                   .containsExactly("verification-artifact.txt");
    }

    @Test
    @DisplayName("Collect the stable download contents")
    void shouldCollectStableDownloadContents() throws Exception {
        Path artifact = temporaryDirectory.resolve("verification-artifact.txt");
        Files.writeString(artifact, "downloaded fixture", StandardCharsets.UTF_8);
        FileSystemDownloadStore downloads = new FileSystemDownloadStore(temporaryDirectory, 500);

        List<FileData> downloadedFiles = downloads.downloadedFiles();

        byte[] content = downloadedFiles.getFirst()
                                        .content();
        assertThat(content).isEqualTo("downloaded fixture".getBytes(StandardCharsets.UTF_8));
    }

    @Test
    @DisplayName("Clear the session directory")
    void shouldClearTheSessionDirectory() throws Exception {
        Path artifact = temporaryDirectory.resolve("verification-artifact.txt");
        Files.writeString(artifact, "downloaded fixture", StandardCharsets.UTF_8);
        FileSystemDownloadStore downloads = new FileSystemDownloadStore(temporaryDirectory, 500);

        downloads.clear();

        assertThat(temporaryDirectory).doesNotExist();
    }

}
