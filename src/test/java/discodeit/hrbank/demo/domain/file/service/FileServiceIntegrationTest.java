package discodeit.hrbank.demo.domain.file.service;

import discodeit.hrbank.demo.domain.file.dto.FileSaveRequestDto;
import discodeit.hrbank.demo.domain.file.dto.FileSaveResponseDto;
import discodeit.hrbank.demo.domain.file.entity.BinaryContent;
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
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:file-service-test;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.sql.init.mode=never"
})
@ActiveProfiles("local")
class FileServiceIntegrationTest {

    private static final Path STORAGE_PATH =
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
                STORAGE_PATH::toString
        );
    }

    private static Path createTempDirectory() {
        try {
            return Files.createTempDirectory(
                    "hrbank-file-test-"
            );
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @AfterAll
    static void cleanUp() throws IOException {
        List<Path> paths;

        try (Stream<Path> stream =
                     Files.walk(STORAGE_PATH)) {

            paths = stream
                    .sorted(Comparator.reverseOrder())
                    .toList();
        }

        for (Path path : paths) {
            Files.deleteIfExists(path);
        }
    }

    @Test
    @DisplayName("실제 파일 저장에 성공한다")
    void saveActualFile() throws IOException {
        // Given
        byte[] data = new byte[]{1, 2, 3};

        FileSaveRequestDto request =
                new FileSaveRequestDto(
                        "test.txt",
                        "text/plain",
                        data
                );

        // When
        FileSaveResponseDto response =
                fileService.save(request);

        BinaryContent savedContent =
                binaryContentRepository
                        .findById(response.id())
                        .orElseThrow();

        Path savedFile = STORAGE_PATH.resolve(
                savedContent.getStoragePath()
        );

        // Then
        assertThat(savedFile).exists();
        assertThat(savedFile).isRegularFile();

        assertThat(Files.readAllBytes(savedFile))
                .isEqualTo(data);
    }

    @Test
    @DisplayName("파일 메타데이터를 실제 DB에 저장한다")
    void saveMetadata() {
        // Given
        FileSaveRequestDto request =
                new FileSaveRequestDto(
                        "metadata.txt",
                        "text/plain",
                        new byte[]{1, 2, 3}
                );

        // When
        FileSaveResponseDto response =
                fileService.save(request);

        BinaryContent savedContent =
                binaryContentRepository
                        .findById(response.id())
                        .orElseThrow();

        // Then
        assertThat(savedContent.getId())
                .isNotNull();

        assertThat(savedContent.getFileName())
                .isEqualTo("metadata.txt");

        assertThat(savedContent.getFileType())
                .isEqualTo("text/plain");

        assertThat(savedContent.getSize())
                .isEqualTo(3L);

        assertThat(savedContent.getStoragePath())
                .isNotBlank();

        assertThat(savedContent.getCreatedAt())
                .isNotNull();
    }

    @Test
    @DisplayName("동일한 파일명을 개별적으로 저장한다")
    void saveSameFileName() {
        // Given
        FileSaveRequestDto request =
                new FileSaveRequestDto(
                        "same.txt",
                        "text/plain",
                        new byte[]{1, 2, 3}
                );

        // When
        FileSaveResponseDto firstResponse =
                fileService.save(request);

        FileSaveResponseDto secondResponse =
                fileService.save(request);

        BinaryContent firstContent =
                binaryContentRepository
                        .findById(firstResponse.id())
                        .orElseThrow();

        BinaryContent secondContent =
                binaryContentRepository
                        .findById(secondResponse.id())
                        .orElseThrow();

        // Then
        assertThat(firstContent.getId())
                .isNotEqualTo(secondContent.getId());

        assertThat(firstContent.getFileName())
                .isEqualTo(secondContent.getFileName());

        assertThat(firstContent.getStoragePath())
                .isNotEqualTo(
                        secondContent.getStoragePath()
                );

        assertThat(STORAGE_PATH.resolve(
                firstContent.getStoragePath()
        )).exists();

        assertThat(STORAGE_PATH.resolve(
                secondContent.getStoragePath()
        )).exists();
    }

    @Test
    @DisplayName("파일 저장 실패 시 DB에 저장하지 않는다")
    void saveFailure() throws IOException {
        // Given
        long beforeCount =
                binaryContentRepository.count();

        FileSaveRequestDto request =
                new FileSaveRequestDto(
                        "failure.txt",
                        "text/plain",
                        new byte[]{1, 2, 3}
                );

        Path backupPath = STORAGE_PATH.resolveSibling(
                STORAGE_PATH.getFileName() + "-backup"
        );

        Files.move(STORAGE_PATH, backupPath);

        try {
            Files.createFile(STORAGE_PATH);

            // When & Then
            assertThatThrownBy(
                    () -> fileService.save(request)
            ).isInstanceOfSatisfying(
                            BusinessLogicException.class,
                            exception -> {
                                assertThat(exception.getExceptionCode())
                                        .isEqualTo(ExceptionCode.FILE_SAVE_FAILED);

                                assertThat(exception.getDetails())
                                        .isNull();
                            }
                    ).hasMessage("파일 저장에 실패했습니다.")
                    .hasCauseInstanceOf(IOException.class);

            assertThat(binaryContentRepository.count())
                    .isEqualTo(beforeCount);

        } finally {
            Files.deleteIfExists(STORAGE_PATH);
            Files.move(backupPath, STORAGE_PATH);
        }
    }

    @Test
    @DisplayName("트랜잭션 롤백 시 DB 데이터와 실제 파일을 정리한다")
    void rollbackFileSave() {
        // Given
        long beforeCount =
                binaryContentRepository.count();

        FileSaveRequestDto request =
                new FileSaveRequestDto(
                        "rollback.txt",
                        "text/plain",
                        new byte[]{1, 2, 3}
                );

        TransactionTemplate transactionTemplate =
                new TransactionTemplate(
                        transactionManager
                );

        // When
        Path savedFile = transactionTemplate.execute(
                status -> {
                    FileSaveResponseDto response =
                            fileService.save(request);

                    BinaryContent savedContent =
                            binaryContentRepository
                                    .findById(response.id())
                                    .orElseThrow();

                    Path path = STORAGE_PATH.resolve(
                            savedContent.getStoragePath()
                    );

                    assertThat(path).exists();

                    status.setRollbackOnly();

                    return path;
                }
        );

        // Then
        assertThat(savedFile).isNotNull();
        assertThat(savedFile).doesNotExist();

        assertThat(binaryContentRepository.count())
                .isEqualTo(beforeCount);
    }
}