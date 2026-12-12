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
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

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
                .isInstanceOfSatisfying(
                        BusinessLogicException.class,
                        exception -> assertThat(
                                exception.getExceptionCode()
                        ).isEqualTo(ExceptionCode.FILE_DATA_REQUIRED)
                )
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
        ).isInstanceOfSatisfying(
                BusinessLogicException.class,
                exception -> assertThat(
                        exception.getExceptionCode()
                ).isEqualTo(ExceptionCode.INVALID_FILE_STORAGE_PATH)
        ).hasMessage("유효하지 않은 파일 저장 경로입니다.");
    }

    @Test
    @DisplayName("파일 저장에 실패하면 공통 커스텀 예외가 발생한다")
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
                .isInstanceOfSatisfying(
                        BusinessLogicException.class,
                        exception -> assertThat(
                                exception.getExceptionCode()
                        ).isEqualTo(ExceptionCode.FILE_SAVE_FAILED)
                )
                .hasMessage("파일 저장에 실패했습니다.")
                .hasCauseInstanceOf(IOException.class);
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

    @Test
    @DisplayName("삭제할 파일을 임시 보관 위치로 이동한다")
    void moveToTrashSuccess() throws IOException {
        // Given
        byte[] data = {1, 2, 3};
        String storagePath = fileStorage.save(data);

        Path originalFile = tempDir.resolve(storagePath);
        Path trashFile = tempDir.resolve(".trash")
                .resolve(storagePath);

        // When
        boolean moved = fileStorage.moveToTrash(storagePath);

        // Then
        assertThat(moved).isTrue();
        assertThat(originalFile).doesNotExist();
        assertThat(trashFile).isRegularFile();
        assertThat(Files.readAllBytes(trashFile))
                .isEqualTo(data);
    }

    @Test
    @DisplayName("임시 보관된 파일을 원래 위치로 복구한다")
    void restoreFromTrashSuccess() throws IOException {
        // Given
        byte[] data = {1, 2, 3};
        String storagePath = fileStorage.save(data);

        fileStorage.moveToTrash(storagePath);

        // When
        fileStorage.restoreFromTrash(storagePath);

        // Then
        Path originalFile = tempDir.resolve(storagePath);
        Path trashFile = tempDir.resolve(".trash")
                .resolve(storagePath);

        assertThat(originalFile).isRegularFile();
        assertThat(trashFile).doesNotExist();
        assertThat(Files.readAllBytes(originalFile))
                .isEqualTo(data);
    }

    @Test
    @DisplayName("임시 보관된 파일을 최종 삭제한다")
    void deleteFromTrashSuccess() {
        // Given
        String storagePath =
                fileStorage.save(new byte[]{1, 2, 3});

        fileStorage.moveToTrash(storagePath);

        // When
        fileStorage.deleteFromTrash(storagePath);

        // Then
        assertThat(tempDir.resolve(storagePath))
                .doesNotExist();

        assertThat(
                tempDir.resolve(".trash").resolve(storagePath)
        ).doesNotExist();
    }

    @Test
    @DisplayName("존재하지 않는 파일을 이동하면 false를 반환한다")
    void moveMissingFile() {
        // Given
        String storagePath = UUID.randomUUID().toString();

        // When
        boolean moved = fileStorage.moveToTrash(storagePath);

        // Then
        assertThat(moved).isFalse();
    }

    @Test
    @DisplayName("임시 파일을 중복 삭제해도 예외가 발생하지 않는다")
    void deleteFromTrashTwice() {
        // Given
        String storagePath =
                fileStorage.save(new byte[]{1, 2, 3});

        fileStorage.moveToTrash(storagePath);
        fileStorage.deleteFromTrash(storagePath);

        // When & Then
        assertThatCode(
                () -> fileStorage.deleteFromTrash(storagePath)
        ).doesNotThrowAnyException();

        assertThat(
                tempDir.resolve(".trash").resolve(storagePath)
        ).doesNotExist();
    }

    @Test
    @DisplayName("임시 보관 위치로 이동에 실패하면 예외가 발생한다")
    void moveToTrashFailure() throws IOException {
        // Given
        byte[] data = {1, 2, 3};
        String storagePath = fileStorage.save(data);

        Files.createFile(tempDir.resolve(".trash"));

        // When & Then
        assertThatThrownBy(
                () -> fileStorage.moveToTrash(storagePath)
        ).isInstanceOfSatisfying(
                        BusinessLogicException.class,
                        exception -> assertThat(
                                exception.getExceptionCode()
                        ).isEqualTo(ExceptionCode.FILE_TRASH_MOVE_FAILED)
                ).hasMessage("Failed to move file to trash.")
                .hasCauseInstanceOf(IOException.class);

        assertThat(tempDir.resolve(storagePath))
                .isRegularFile();

        assertThat(
                Files.readAllBytes(tempDir.resolve(storagePath))
        ).isEqualTo(data);
    }

    @Test
    @DisplayName("복구할 파일이 존재하지 않으면 예외가 발생한다")
    void restoreFromTrashFailure() {
        // Given
        String storagePath = UUID.randomUUID().toString();

        // When & Then
        assertThatThrownBy(
                () -> fileStorage.restoreFromTrash(storagePath)
        ).isInstanceOfSatisfying(
                        BusinessLogicException.class,
                        exception -> assertThat(
                                exception.getExceptionCode()
                        ).isEqualTo(ExceptionCode.FILE_RESTORE_NOT_FOUND)
                ).hasMessage("File to restore was not found.")
                .hasCauseInstanceOf(NoSuchFileException.class);
    }

    @Test
    @DisplayName("임시 파일 최종 삭제에 실패하면 예외가 발생한다")
    void deleteFromTrashFailure() throws IOException {
        // Given
        String storagePath = UUID.randomUUID().toString();

        Path trashFile = tempDir.resolve(".trash")
                .resolve(storagePath);

        Files.createDirectories(trashFile);
        Files.createFile(trashFile.resolve("child.txt"));

        // When & Then
        assertThatThrownBy(
                () -> fileStorage.deleteFromTrash(storagePath)
        ).isInstanceOfSatisfying(
                        BusinessLogicException.class,
                        exception -> assertThat(
                                exception.getExceptionCode()
                        ).isEqualTo(ExceptionCode.FILE_TRASH_DELETE_FAILED)
                ).hasMessage("Failed to delete file from trash.")
                .hasCauseInstanceOf(IOException.class);

        assertThat(trashFile.resolve("child.txt")).exists();
    }

    @Test
    @DisplayName("특정 파일을 삭제해도 다른 파일에 영향을 주지 않는다")
    void deleteDoesNotAffectOtherFiles() throws IOException {
        // Given
        byte[] firstData = {1, 2, 3};
        byte[] secondData = {4, 5, 6};

        String firstPath = fileStorage.save(firstData);
        String secondPath = fileStorage.save(secondData);

        // When
        fileStorage.moveToTrash(firstPath);
        fileStorage.deleteFromTrash(firstPath);

        // Then
        assertThat(tempDir.resolve(firstPath))
                .doesNotExist();

        assertThat(
                tempDir.resolve(".trash").resolve(firstPath)
        ).doesNotExist();

        assertThat(tempDir.resolve(secondPath))
                .isRegularFile();

        assertThat(
                Files.readAllBytes(tempDir.resolve(secondPath))
        ).isEqualTo(secondData);
    }

    @Test
    @DisplayName("잘못된 임시 보관 경로는 허용하지 않는다")
    void rejectInvalidTrashPath() {
        // Given
        String invalidPath = "../test.txt";

        // When & Then
        assertThatThrownBy(
                () -> fileStorage.moveToTrash(invalidPath)
        ).isInstanceOfSatisfying(
                BusinessLogicException.class,
                exception -> assertThat(
                        exception.getExceptionCode()
                ).isEqualTo(ExceptionCode.INVALID_FILE_STORAGE_PATH)
        ).hasMessage("유효하지 않은 파일 저장 경로입니다.");

        assertThatThrownBy(
                () -> fileStorage.restoreFromTrash(invalidPath)
        ).isInstanceOfSatisfying(
                BusinessLogicException.class,
                exception -> assertThat(
                        exception.getExceptionCode()
                ).isEqualTo(ExceptionCode.INVALID_FILE_STORAGE_PATH)
        ).hasMessage("유효하지 않은 파일 저장 경로입니다.");

        assertThatThrownBy(
                () -> fileStorage.deleteFromTrash(invalidPath)
        ).isInstanceOfSatisfying(
                BusinessLogicException.class,
                exception -> assertThat(
                        exception.getExceptionCode()
                ).isEqualTo(ExceptionCode.INVALID_FILE_STORAGE_PATH)
        ).hasMessage("유효하지 않은 파일 저장 경로입니다.");
    }
}