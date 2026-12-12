package discodeit.hrbank.demo.domain.file.storage;

import discodeit.hrbank.demo.global.exception.BusinessLogicException;
import discodeit.hrbank.demo.global.exception.ExceptionCode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LocalFileStorageDownloadTest {

    @TempDir
    Path tempDir;

    private LocalFileStorage fileStorage;

    @BeforeEach
    void setUp() {
        fileStorage = new LocalFileStorage(tempDir.toString());
    }

    @Test
    @DisplayName("저장된 파일 정상 조회")
    void readSuccess() {
        // Given
        byte[] data = "Hello HR Bank"
                .getBytes(StandardCharsets.UTF_8);

        String storagePath = fileStorage.save(data);

        // When
        byte[] result = fileStorage.read(storagePath);

        // Then
        assertThat(result).isNotNull();
        assertThat(result).hasSize(data.length);
    }

    @Test
    @DisplayName("원본 파일과 다운로드 데이터 일치")
    void readOriginalData() {
        // Given
        byte[] data = {1, 2, 3, 4, 5};
        String storagePath = fileStorage.save(data);

        // When
        byte[] result = fileStorage.read(storagePath);

        // Then
        assertThat(result).containsExactly(data);
    }

    @Test
    @DisplayName("빈 파일 정상 조회")
    void readEmptyFile() {
        // Given
        byte[] data = new byte[0];
        String storagePath = fileStorage.save(data);

        // When
        byte[] result = fileStorage.read(storagePath);

        // Then
        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("존재하지 않는 파일 조회 실패")
    void readNonexistentFile() {
        // Given
        String storagePath = UUID.randomUUID().toString();

        // When & Then
        assertThatThrownBy(() ->
                fileStorage.read(storagePath))
                .isInstanceOfSatisfying(
                        BusinessLogicException.class,
                        exception -> {
                            assertThat(exception.getExceptionCode())
                                    .isEqualTo(
                                            ExceptionCode.STORED_FILE_NOT_FOUND
                                    );

                            assertThat(exception.getDetails())
                                    .isNull();
                        }
                )
                .hasMessage("Stored file not found.")
                .hasCauseInstanceOf(NoSuchFileException.class);
    }

    @Test
    @DisplayName("잘못된 저장 경로 조회 실패")
    void readInvalidStoragePath() {
        // Given
        String storagePath = "../invalid-file";

        // When & Then
        assertThatThrownBy(() ->
                fileStorage.read(storagePath))
                .isInstanceOfSatisfying(
                        BusinessLogicException.class,
                        exception -> {
                            assertThat(exception.getExceptionCode())
                                    .isEqualTo(
                                            ExceptionCode.INVALID_FILE_STORAGE_PATH
                                    );

                            assertThat(exception.getDetails())
                                    .isNull();
                        }
                )
                .hasMessage("유효하지 않은 파일 저장 경로입니다.")
                .hasNoCause();
    }

    @Test
    @DisplayName("파일 읽기 실패 시 예외 발생")
    void readFailure() throws IOException {
        // Given
        String storagePath = UUID.randomUUID().toString();

        Files.createDirectory(tempDir.resolve(storagePath));

        // When & Then
        assertThatThrownBy(() ->
                fileStorage.read(storagePath))
                .isInstanceOfSatisfying(
                        BusinessLogicException.class,
                        exception -> {
                            assertThat(exception.getExceptionCode())
                                    .isEqualTo(
                                            ExceptionCode.FILE_READ_FAILED
                                    );

                            assertThat(exception.getDetails())
                                    .isNull();
                        }
                )
                .hasMessage("Failed to read file.")
                .hasCauseInstanceOf(IOException.class);
    }
}