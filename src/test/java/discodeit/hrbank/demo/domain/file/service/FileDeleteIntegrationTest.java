package discodeit.hrbank.demo.domain.file.service;

import discodeit.hrbank.demo.domain.file.dto.FileSaveRequestDto;
import discodeit.hrbank.demo.domain.file.dto.FileSaveResponseDto;
import discodeit.hrbank.demo.domain.file.repository.BinaryContentRepository;
import discodeit.hrbank.demo.global.exception.BusinessLogicException;
import discodeit.hrbank.demo.global.exception.ExceptionCode;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:file-delete-test;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.sql.init.mode=never"
})
@ActiveProfiles("local")
class FileDeleteIntegrationTest {

    private static final Path STORAGE_DIRECTORY =
            createTempDirectory();

    @Autowired
    private FileService fileService;

    @Autowired
    private BinaryContentRepository binaryContentRepository;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @DynamicPropertySource
    static void registerProperties(
            DynamicPropertyRegistry registry
    ) {
        registry.add(
                "hrbank.file.storage-path",
                STORAGE_DIRECTORY::toString
        );
    }

    private static Path createTempDirectory() {
        try {
            return Files.createTempDirectory(
                    "file-delete-test-"
            );
        } catch (IOException e) {
            throw new IllegalStateException(
                    "Failed to create test directory.",
                    e
            );
        }
    }

    @AfterAll
    static void cleanUp() throws IOException {
        try (Stream<Path> paths =
                     Files.walk(STORAGE_DIRECTORY)) {

            for (Path path : paths
                    .sorted(Comparator.reverseOrder())
                    .toList()) {

                Files.deleteIfExists(path);
            }
        }
    }

    @Test
    @DisplayName("파일 삭제 시 실제 파일과 메타데이터가 삭제된다")
    void deleteFileSuccess() {
        // Given
        FileSaveResponseDto savedFile = saveFile(
                "delete.txt",
                new byte[]{1, 2, 3}
        );

        Long fileId = savedFile.id();
        String storagePath = getStoragePath(fileId);

        Path originalFile =
                STORAGE_DIRECTORY.resolve(storagePath);

        Path trashFile =
                getTrashFile(storagePath);

        // When
        fileService.delete(fileId);

        // Then
        assertThat(
                binaryContentRepository.existsById(fileId)
        ).isFalse();

        assertThat(originalFile).doesNotExist();
        assertThat(trashFile).doesNotExist();
    }

    @Test
    @DisplayName("존재하지 않는 파일을 삭제하면 예외가 발생한다")
    void deleteNonexistentFile() {
        // Given
        Long fileId = Long.MAX_VALUE;

        // When & Then
        assertThatThrownBy(
                () -> fileService.delete(fileId)
        ).isInstanceOfSatisfying(
                BusinessLogicException.class,
                exception -> {
                    assertThat(exception.getExceptionCode())
                            .isEqualTo(ExceptionCode.FILE_NOT_FOUND);

                    assertThat(exception.getDetails())
                            .isEqualTo("fileId: " + fileId);
                }
        ).hasMessage("File not found.");
    }

    @Test
    @DisplayName("중복 삭제 요청 시 예외가 발생한다")
    void deleteTwice() {
        // Given
        FileSaveResponseDto savedFile = saveFile(
                "duplicate.txt",
                new byte[]{1, 2, 3}
        );

        Long fileId = savedFile.id();

        fileService.delete(fileId);

        // When & Then
        assertThatThrownBy(
                () -> fileService.delete(fileId)
        ).isInstanceOfSatisfying(
                BusinessLogicException.class,
                exception -> {
                    assertThat(exception.getExceptionCode())
                            .isEqualTo(ExceptionCode.FILE_NOT_FOUND);

                    assertThat(exception.getDetails())
                            .isEqualTo("fileId: " + fileId);
                }
        ).hasMessage("File not found.");
    }

    @Test
    @DisplayName("실제 파일이 없어도 메타데이터를 삭제한다")
    void deleteMissingPhysicalFile() throws IOException {
        // Given
        FileSaveResponseDto savedFile = saveFile(
                "missing.txt",
                new byte[]{1, 2, 3}
        );

        Long fileId = savedFile.id();

        String storagePath = getStoragePath(fileId);

        Files.delete(
                STORAGE_DIRECTORY.resolve(storagePath)
        );

        // When
        fileService.delete(fileId);

        // Then
        assertThat(
                binaryContentRepository.existsById(fileId)
        ).isFalse();
    }

    @Test
    @DisplayName("트랜잭션 롤백 시 실제 파일과 메타데이터가 복구된다")
    void rollbackFileDelete() throws IOException {
        // Given
        byte[] data = {1, 2, 3};

        FileSaveResponseDto savedFile = saveFile(
                "rollback.txt",
                data
        );

        Long fileId = savedFile.id();
        String storagePath = getStoragePath(fileId);

        Path originalFile =
                STORAGE_DIRECTORY.resolve(storagePath);

        Path trashFile =
                getTrashFile(storagePath);

        TransactionTemplate transactionTemplate =
                new TransactionTemplate(transactionManager);

        // When
        transactionTemplate.executeWithoutResult(status -> {

            fileService.delete(fileId);

            assertThat(originalFile).doesNotExist();
            assertThat(trashFile).exists();

            status.setRollbackOnly();
        });

        // Then
        assertThat(
                binaryContentRepository.existsById(fileId)
        ).isTrue();

        assertThat(originalFile).isRegularFile();
        assertThat(trashFile).doesNotExist();

        assertThat(
                Files.readAllBytes(originalFile)
        ).isEqualTo(data);
    }

    @Test
    @DisplayName("파일 이동 실패 시 메타데이터와 원본 파일이 유지된다")
    void deleteFailure() throws IOException {
        // Given
        byte[] data = {1, 2, 3};

        FileSaveResponseDto savedFile = saveFile(
                "failure.txt",
                data
        );

        Long fileId = savedFile.id();
        String storagePath = getStoragePath(fileId);

        Path originalFile =
                STORAGE_DIRECTORY.resolve(storagePath);

        Path trashFile =
                getTrashFile(storagePath);

        Files.createDirectories(trashFile.getParent());

        Files.createFile(trashFile);

        try {
            // When & Then
            assertThatThrownBy(
                    () -> fileService.delete(fileId)
            ).isInstanceOfSatisfying(
                            BusinessLogicException.class,
                            exception -> {
                                assertThat(exception.getExceptionCode())
                                        .isEqualTo(
                                                ExceptionCode.FILE_TRASH_MOVE_FAILED
                                        );

                                assertThat(exception.getDetails())
                                        .isNull();
                            }
                    ).hasMessage("Failed to move file to trash.")
                    .hasCauseInstanceOf(IOException.class);

            assertThat(
                    binaryContentRepository.existsById(fileId)
            ).isTrue();

            assertThat(originalFile).isRegularFile();

            assertThat(
                    Files.readAllBytes(originalFile)
            ).isEqualTo(data);

        } finally {
            Files.deleteIfExists(trashFile);
        }
    }

    @Test
    @DisplayName("특정 파일을 삭제해도 다른 파일에 영향을 주지 않는다")
    void deleteDoesNotAffectOtherFiles() throws IOException {
        // Given
        byte[] firstData = {1, 2, 3};
        byte[] secondData = {4, 5, 6};

        FileSaveResponseDto firstFile = saveFile(
                "same.txt",
                firstData
        );

        FileSaveResponseDto secondFile = saveFile(
                "same.txt",
                secondData
        );

        String firstPath =
                getStoragePath(firstFile.id());

        String secondPath =
                getStoragePath(secondFile.id());

        // When
        fileService.delete(firstFile.id());

        // Then
        assertThat(
                binaryContentRepository.existsById(
                        firstFile.id()
                )
        ).isFalse();

        assertThat(
                binaryContentRepository.existsById(
                        secondFile.id()
                )
        ).isTrue();

        assertThat(
                STORAGE_DIRECTORY.resolve(firstPath)
        ).doesNotExist();

        assertThat(
                STORAGE_DIRECTORY.resolve(secondPath)
        ).isRegularFile();

        assertThat(
                Files.readAllBytes(
                        STORAGE_DIRECTORY.resolve(secondPath)
                )
        ).isEqualTo(secondData);
    }

    private FileSaveResponseDto saveFile(
            String fileName,
            byte[] data
    ) {
        return fileService.save(
                new FileSaveRequestDto(
                        fileName,
                        "text/plain",
                        data
                )
        );
    }

    private String getStoragePath(Long fileId) {
        return binaryContentRepository.findById(fileId)
                .orElseThrow()
                .getStoragePath();
    }

    private Path getTrashFile(String storagePath) {
        return STORAGE_DIRECTORY
                .resolve(".trash")
                .resolve(storagePath);
    }
}