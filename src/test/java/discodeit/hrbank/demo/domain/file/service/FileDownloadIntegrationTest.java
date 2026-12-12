package discodeit.hrbank.demo.domain.file.service;

import discodeit.hrbank.demo.domain.file.dto.FileDownloadResponseDto;
import discodeit.hrbank.demo.domain.file.dto.FileSaveRequestDto;
import discodeit.hrbank.demo.domain.file.dto.FileSaveResponseDto;
import discodeit.hrbank.demo.domain.file.entity.BinaryContent;
import discodeit.hrbank.demo.domain.file.repository.BinaryContentRepository;
import discodeit.hrbank.demo.domain.file.storage.FileStorage;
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

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.Comparator;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:file-download-test;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.sql.init.mode=never"
})
@ActiveProfiles("local")
class FileDownloadIntegrationTest {

    private static final Path STORAGE_PATH =
            createTempDirectory();

    @Autowired
    private FileService fileService;

    @Autowired
    private FileStorage fileStorage;

    @Autowired
    private BinaryContentRepository binaryContentRepository;

    private static Path createTempDirectory() {
        try {
            return Files.createTempDirectory("file-download-test-");
        } catch (IOException e) {
            throw new IllegalStateException(
                    "Failed to create test directory.", e
            );
        }
    }

    @DynamicPropertySource
    static void registerProperties(
            DynamicPropertyRegistry registry
    ) {
        registry.add(
                "hrbank.file.storage-path",
                STORAGE_PATH::toString
        );
    }

    @AfterAll
    static void cleanUp() throws IOException {
        try (var paths = Files.walk(STORAGE_PATH)) {
            for (Path path : paths
                    .sorted(Comparator.reverseOrder())
                    .toList()) {

                Files.deleteIfExists(path);
            }
        }
    }

    @Test
    @DisplayName("실제 파일 저장 후 다운로드")
    void downloadSavedFile() {
        // Given
        byte[] data = {1, 2, 3, 4, 5};

        FileSaveResponseDto saved = fileService.save(
                new FileSaveRequestDto(
                        "test.txt",
                        "text/plain",
                        data
                )
        );

        // When
        FileDownloadResponseDto result =
                fileService.download(saved.id());

        // Then
        assertThat(result.id()).isEqualTo(saved.id());
        assertThat(result.data()).containsExactly(data);
        assertThat(result.size()).isEqualTo(data.length);
    }

    @Test
    @DisplayName("다운로드 시 원본 파일명 유지")
    void downloadOriginalFileName() {
        // Given
        FileSaveResponseDto saved = fileService.save(
                new FileSaveRequestDto(
                        "직원정보.csv",
                        "text/csv",
                        new byte[]{1, 2, 3}
                )
        );

        // When
        FileDownloadResponseDto result =
                fileService.download(saved.id());

        // Then
        assertThat(result.fileName())
                .isEqualTo("직원정보.csv");

        assertThat(result.fileType())
                .isEqualTo("text/csv");
    }

    @Test
    @DisplayName("원본 파일과 다운로드 데이터 일치")
    void downloadOriginalData() {
        // Given
        byte[] data = "HR Bank 파일 다운로드 테스트"
                .getBytes(StandardCharsets.UTF_8);

        FileSaveResponseDto saved = fileService.save(
                new FileSaveRequestDto(
                        "original.txt",
                        "text/plain",
                        data
                )
        );

        // When
        FileDownloadResponseDto result =
                fileService.download(saved.id());

        // Then
        assertThat(result.data()).containsExactly(data);
    }

    @Test
    @DisplayName("DB 파일 메타데이터와 다운로드 정보 일치")
    void downloadMetadata() {
        // Given
        FileSaveResponseDto saved = fileService.save(
                new FileSaveRequestDto(
                        "metadata.txt",
                        "text/plain",
                        new byte[]{1, 2, 3}
                )
        );

        BinaryContent metadata =
                binaryContentRepository.findById(saved.id())
                        .orElseThrow();

        // When
        FileDownloadResponseDto result =
                fileService.download(saved.id());

        // Then
        assertThat(result.id())
                .isEqualTo(metadata.getId());

        assertThat(result.fileName())
                .isEqualTo(metadata.getFileName());

        assertThat(result.fileType())
                .isEqualTo(metadata.getFileType());

        assertThat(result.size())
                .isEqualTo(metadata.getSize());
    }

    @Test
    @DisplayName("존재하지 않는 파일 ID 다운로드 실패")
    void downloadNonexistentFile() {
        // Given
        Long fileId = Long.MAX_VALUE;

        // When & Then
        assertThatThrownBy(() ->
                fileService.download(fileId))
                .isInstanceOfSatisfying(
                        BusinessLogicException.class,
                        exception -> {
                            assertThat(exception.getExceptionCode())
                                    .isEqualTo(ExceptionCode.FILE_NOT_FOUND);

                            assertThat(exception.getDetails())
                                    .isEqualTo("fileId: " + fileId);
                        }
                )
                .hasMessage("File not found.");
    }

    @Test
    @DisplayName("메타데이터는 있지만 실제 파일이 없는 경우")
    void downloadMissingStoredFile() {
        // Given
        FileSaveResponseDto saved = fileService.save(
                new FileSaveRequestDto(
                        "missing.txt",
                        "text/plain",
                        new byte[]{1, 2, 3}
                )
        );

        BinaryContent metadata =
                binaryContentRepository.findById(saved.id())
                        .orElseThrow();

        fileStorage.delete(metadata.getStoragePath());

        // When & Then
        assertThatThrownBy(() ->
                fileService.download(saved.id()))
                .isInstanceOfSatisfying(
                        BusinessLogicException.class,
                        exception -> {
                            assertThat(exception.getExceptionCode())
                                    .isEqualTo(ExceptionCode.STORED_FILE_NOT_FOUND);

                            assertThat(exception.getDetails())
                                    .isNull();
                        }
                )
                .hasMessage("Stored file not found.")
                .hasCauseInstanceOf(NoSuchFileException.class);
    }
}