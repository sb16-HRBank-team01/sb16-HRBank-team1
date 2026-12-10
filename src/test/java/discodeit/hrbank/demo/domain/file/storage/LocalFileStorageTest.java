package discodeit.hrbank.demo.domain.file.storage;

import discodeit.hrbank.demo.domain.file.exception.FileStorageException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.*;

class LocalFileStorageTest {

    @TempDir
    Path tempDir;

    private LocalFileStorage fileStorage;

    @BeforeEach
    void setUp() {
        fileStorage = new LocalFileStorage(
                tempDir.toString()
        );
    }

    @Test
    @DisplayName("실제 파일 저장에 성공한다")
    void saveSuccess() throws IOException {
        // Given
        byte[] data = "test file".getBytes(
                StandardCharsets.UTF_8
        );

        // When
        String storagePath = fileStorage.save(data);

        // Then
        Path savedFile = tempDir.resolve(storagePath);

        assertThat(savedFile).exists();
        assertThat(savedFile).isRegularFile();
    }

    @Test
    @DisplayName("저장된 파일 데이터가 원본과 일치한다")
    void savedDataMatchesOriginal() throws IOException {
        // Given
        byte[] data = "original data".getBytes(
                StandardCharsets.UTF_8
        );

        // When
        String storagePath = fileStorage.save(data);

        // Then
        byte[] savedData = Files.readAllBytes(
                tempDir.resolve(storagePath)
        );

        assertThat(savedData).isEqualTo(data);
    }

    @Test
    @DisplayName("동일한 데이터를 저장해도 고유한 경로를 생성한다")
    void generateUniqueStoragePath() {
        // Given
        byte[] data = "same data".getBytes(
                StandardCharsets.UTF_8
        );

        // When
        String firstPath = fileStorage.save(data);
        String secondPath = fileStorage.save(data);

        // Then
        assertThat(firstPath).isNotEqualTo(secondPath);
        assertThat(tempDir.resolve(firstPath)).exists();
        assertThat(tempDir.resolve(secondPath)).exists();
    }

    @Test
    @DisplayName("저장 폴더가 존재하지 않으면 자동으로 생성한다")
    void createStorageDirectory() {
        // Given
        Path storageDirectory = tempDir.resolve("files");

        LocalFileStorage storage =
                new LocalFileStorage(
                        storageDirectory.toString()
                );

        byte[] data = "test".getBytes(
                StandardCharsets.UTF_8
        );

        // When
        String storagePath = storage.save(data);

        // Then
        assertThat(storageDirectory).isDirectory();
        assertThat(
                storageDirectory.resolve(storagePath)
        ).exists();
    }

    @Test
    @DisplayName("파일 데이터가 null이면 예외가 발생한다")
    void saveNullData() {
        // Given
        byte[] data = null;

        // When & Then
        assertThatThrownBy(() -> fileStorage.save(data))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("파일 데이터는 필수입니다.");
    }

    @Test
    @DisplayName("잘못된 파일 저장 경로는 허용하지 않는다")
    void rejectInvalidStoragePath() {
        // Given
        String invalidPath = "../test.txt";

        // When & Then
        assertThatThrownBy(
                () -> fileStorage.delete(invalidPath)
        )
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("유효하지 않은 파일 저장 경로입니다.");
    }

    @Test
    @DisplayName("파일 저장에 실패하면 전용 예외가 발생한다")
    void saveFailure() throws IOException {
        // Given
        Path invalidDirectory = tempDir.resolve("invalid");

        Files.createFile(invalidDirectory);

        LocalFileStorage storage =
                new LocalFileStorage(
                        invalidDirectory.toString()
                );

        byte[] data = "test".getBytes(
                StandardCharsets.UTF_8
        );

        // When & Then
        assertThatThrownBy(() -> storage.save(data))
                .isInstanceOf(FileStorageException.class)
                .hasMessage("파일 저장에 실패했습니다.");
    }

    @Test
    @DisplayName("저장된 실제 파일을 삭제한다")
    void deleteSuccess() {
        // Given
        byte[] data = "delete test".getBytes(
                StandardCharsets.UTF_8
        );

        String storagePath = fileStorage.save(data);

        // When
        fileStorage.delete(storagePath);

        // Then
        assertThat(
                tempDir.resolve(storagePath)
        ).doesNotExist();
    }
}