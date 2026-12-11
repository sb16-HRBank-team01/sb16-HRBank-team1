package discodeit.hrbank.demo.domain.backup.service;

import discodeit.hrbank.demo.domain.backup.dto.BackupResponseDto;
import discodeit.hrbank.demo.domain.backup.entity.BackupHistoryStatus;
import discodeit.hrbank.demo.domain.backup.repository.BackupHistoryRepository;
import discodeit.hrbank.demo.domain.file.dto.FileDownloadResponseDto;
import discodeit.hrbank.demo.domain.file.entity.BinaryContent;
import discodeit.hrbank.demo.domain.file.repository.BinaryContentRepository;
import discodeit.hrbank.demo.domain.file.service.FileService;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:backup-file-test;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.sql.init.mode=never"
})
@ActiveProfiles("local")
class BackupFileIntegrationTest {

    private static final Path STORAGE_PATH =
            createTempDirectory();

    @TempDir
    Path tempDirectory;

    @Autowired
    private BackupService backupService;

    @Autowired
    private BackupHistoryService backupHistoryService;

    @Autowired
    private BackupHistoryRepository backupHistoryRepository;

    @Autowired
    private BinaryContentRepository binaryContentRepository;

    @Autowired
    private FileService fileService;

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
                    "hrbank-backup-file-test-"
            );
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @BeforeEach
    void setUp() {
        backupHistoryRepository.deleteAll();
    }

    @AfterAll
    static void cleanUp() throws IOException {
        List<Path> paths;

        try (Stream<Path> stream = Files.walk(STORAGE_PATH)) {
            paths = stream
                    .sorted(Comparator.reverseOrder())
                    .toList();
        }

        for (Path path : paths) {
            Files.deleteIfExists(path);
        }
    }

    @Test
    @DisplayName("백업 파일 통합 테스트 환경이 정상적으로 구성된다")
    void contextLoads() {
        // Then
        assertThat(backupService).isNotNull();
        assertThat(backupHistoryService).isNotNull();
        assertThat(backupHistoryRepository).isNotNull();
        assertThat(binaryContentRepository).isNotNull();
        assertThat(fileService).isNotNull();
        assertThat(transactionManager).isNotNull();
        assertThat(STORAGE_PATH).isDirectory();
    }

    @Test
    @DisplayName("백업 성공 시 CSV 파일과 메타데이터를 저장한다")
    void saveBackupCsv() throws IOException {
        // Given
        BackupResponseDto history =
                backupHistoryService.createBackupHistory("system");

        String csvData = "ID,NAME\n1,Employee";

        Path csvPath = Files.writeString(
                tempDirectory.resolve("backup.csv"),
                csvData,
                StandardCharsets.UTF_8
        );

        long beforeCount = binaryContentRepository.count();

        // When
        BackupResponseDto response =
                backupHistoryService.updateToCompleted(
                        history.id(),
                        csvPath
                );

        // Then
        assertThat(response.status())
                .isEqualTo(BackupHistoryStatus.COMPLETED);

        assertThat(response.fileId()).isNotNull();
        assertThat(response.endedAt()).isNotNull();

        BinaryContent file = binaryContentRepository
                .findById(response.fileId())
                .orElseThrow();

        assertThat(file.getFileName())
                .isEqualTo("backup.csv");

        assertThat(file.getFileType())
                .isEqualTo("text/csv");

        assertThat(file.getSize())
                .isEqualTo(
                        (long) csvData.getBytes(
                                StandardCharsets.UTF_8
                        ).length
                );

        Path savedPath = STORAGE_PATH.resolve(
                file.getStoragePath()
        );

        assertThat(savedPath).isRegularFile();

        assertThat(Files.readString(savedPath))
                .isEqualTo(csvData);

        assertThat(binaryContentRepository.count())
                .isEqualTo(beforeCount + 1);

        assertThat(
                backupHistoryService
                        .findLatestBackup(
                                BackupHistoryStatus.COMPLETED
                        )
                        .fileId()
        ).isEqualTo(response.fileId());
    }

    @Test
    @DisplayName("백업 실패 시 오류 로그 파일을 저장한다")
    void saveBackupErrorLog() throws IOException {
        // Given
        BackupResponseDto history =
                backupHistoryService.createBackupHistory("system");

        String logData = "Backup failed";

        Path logPath = Files.writeString(
                tempDirectory.resolve("backup-error.log"),
                logData,
                StandardCharsets.UTF_8
        );

        // When
        BackupResponseDto response =
                backupHistoryService.updateToFailed(
                        history.id(),
                        logPath
                );

        // Then
        assertThat(response.status())
                .isEqualTo(BackupHistoryStatus.FAILED);

        assertThat(response.fileId()).isNotNull();
        assertThat(response.endedAt()).isNotNull();

        BinaryContent file = binaryContentRepository
                .findById(response.fileId())
                .orElseThrow();

        assertThat(file.getFileName())
                .isEqualTo("backup-error.log");

        assertThat(file.getFileType())
                .isEqualTo("text/plain");

        Path savedPath = STORAGE_PATH.resolve(
                file.getStoragePath()
        );

        assertThat(savedPath).isRegularFile();

        assertThat(Files.readString(savedPath))
                .isEqualTo(logData);

        assertThat(
                backupHistoryService
                        .findLatestBackup(
                                BackupHistoryStatus.FAILED
                        )
                        .fileId()
        ).isEqualTo(response.fileId());
    }

    @Test
    @DisplayName("저장된 백업 CSV 파일을 다운로드한다")
    void downloadBackupCsv() throws IOException {
        // Given
        BackupResponseDto history =
                backupHistoryService.createBackupHistory("system");

        byte[] data = "ID,NAME\n1,Employee"
                .getBytes(StandardCharsets.UTF_8);

        Path csvPath = Files.write(
                tempDirectory.resolve("download.csv"),
                data
        );

        BackupResponseDto completed =
                backupHistoryService.updateToCompleted(
                        history.id(),
                        csvPath
                );

        // When
        FileDownloadResponseDto response =
                fileService.download(completed.fileId());

        // Then
        assertThat(response.id())
                .isEqualTo(completed.fileId());

        assertThat(response.fileName())
                .isEqualTo("download.csv");

        assertThat(response.fileType())
                .isEqualTo("text/csv");

        assertThat(response.data())
                .isEqualTo(data);
    }

    @Test
    @DisplayName("저장된 백업 오류 로그 파일을 다운로드한다")
    void downloadBackupErrorLog() throws IOException {
        // Given
        BackupResponseDto history =
                backupHistoryService.createBackupHistory("system");

        byte[] data = "Backup error"
                .getBytes(StandardCharsets.UTF_8);

        Path logPath = Files.write(
                tempDirectory.resolve("download-error.log"),
                data
        );

        BackupResponseDto failed =
                backupHistoryService.updateToFailed(
                        history.id(),
                        logPath
                );

        // When
        FileDownloadResponseDto response =
                fileService.download(failed.fileId());

        // Then
        assertThat(response.id())
                .isEqualTo(failed.fileId());

        assertThat(response.fileName())
                .isEqualTo("download-error.log");

        assertThat(response.fileType())
                .isEqualTo("text/plain");

        assertThat(response.data())
                .isEqualTo(data);
    }

    @Test
    @DisplayName("진행 중인 백업은 파일 ID가 null이다")
    void inProgressWithoutFile() {
        // When
        BackupResponseDto response =
                backupHistoryService.createBackupHistory("system");

        // Then
        assertThat(response.status())
                .isEqualTo(BackupHistoryStatus.IN_PROGRESS);

        assertThat(response.fileId()).isNull();
        assertThat(response.endedAt()).isNull();
    }

    @Test
    @DisplayName("변경 사항이 없으면 백업을 건너뛰고 파일 ID는 null이다")
    void skippedWithoutFile() throws IOException {
        // Given
        BackupResponseDto history =
                backupHistoryService.createBackupHistory("system");

        Path csvPath = Files.writeString(
                tempDirectory.resolve("completed.csv"),
                "ID,NAME"
        );

        backupHistoryService.updateToCompleted(
                history.id(),
                csvPath
        );

        long beforeCount = binaryContentRepository.count();

        // When
        BackupResponseDto response =
                backupHistoryService.createBackupHistory("system");

        // Then
        assertThat(response.status())
                .isEqualTo(BackupHistoryStatus.SKIPPED);

        assertThat(response.fileId()).isNull();

        assertThat(binaryContentRepository.count())
                .isEqualTo(beforeCount);
    }

    @Test
    @DisplayName("오류 로그 저장 실패 시 파일 없이 실패 상태를 기록한다")
    void failedWithoutFile() {
        // Given
        BackupResponseDto history =
                backupHistoryService.createBackupHistory("system");

        long beforeCount = binaryContentRepository.count();

        // When
        BackupResponseDto response =
                backupHistoryService.updateToFailedWithoutFile(
                        history.id()
                );

        // Then
        assertThat(response.status())
                .isEqualTo(BackupHistoryStatus.FAILED);

        assertThat(response.fileId()).isNull();
        assertThat(response.endedAt()).isNotNull();

        assertThat(binaryContentRepository.count())
                .isEqualTo(beforeCount);

        assertThat(
                backupHistoryRepository.existsByStatus(
                        BackupHistoryStatus.IN_PROGRESS
                )
        ).isFalse();
    }

    @Test
    @DisplayName("백업 저장 롤백 시 파일과 메타데이터를 제거한다")
    void rollbackBackupFile() throws IOException {
        // Given
        BackupResponseDto history =
                backupHistoryService.createBackupHistory("system");

        Path csvPath = Files.writeString(
                tempDirectory.resolve("rollback.csv"),
                "ID,NAME"
        );

        long beforeCount = binaryContentRepository.count();

        // When
        Path savedPath =
                new TransactionTemplate(transactionManager)
                        .execute(status -> {
                            BackupResponseDto response =
                                    backupHistoryService.updateToCompleted(
                                            history.id(),
                                            csvPath
                                    );

                            BinaryContent file =
                                    binaryContentRepository
                                            .findById(response.fileId())
                                            .orElseThrow();

                            Path path = STORAGE_PATH.resolve(
                                    file.getStoragePath()
                            );

                            assertThat(path).exists();

                            status.setRollbackOnly();

                            return path;
                        });

        // Then
        assertThat(savedPath).isNotNull();
        assertThat(savedPath).doesNotExist();

        assertThat(binaryContentRepository.count())
                .isEqualTo(beforeCount);

        assertThat(
                backupHistoryRepository
                        .findById(history.id())
                        .orElseThrow()
                        .getStatus()
        ).isEqualTo(BackupHistoryStatus.IN_PROGRESS);
    }

    @Test
    void multipleBackupHistoriesReferenceSameFile() {
        // 첫 번째 추가 테스트
    }

    @Test
    void preventReferencedBackupFileDeletion() {
        // 두 번째 추가 테스트
    }
    
}