package discodeit.hrbank.demo.domain.backup.service;

import discodeit.hrbank.demo.domain.backup.dto.BackupResponseDto;
import discodeit.hrbank.demo.domain.backup.entity.BackupHistoryStatus;
import discodeit.hrbank.demo.domain.employee.repository.EmployeeRepository;
import discodeit.hrbank.demo.global.exception.BusinessLogicException;
import discodeit.hrbank.demo.global.exception.ExceptionCode;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.test.util.ReflectionTestUtils;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class BackupCsvManagerTest {

    @TempDir
    Path tempDirectory;

    private EmployeeRepository employeeRepository;
    private BackupCsvManager backupCsvManager;

    private Path csvDirectory;
    private Path logDirectory;

    private BackupResponseDto historyDto;

    @BeforeEach
    void setUp() {
        employeeRepository = mock(EmployeeRepository.class);
        EntityManager entityManager = mock(EntityManager.class);

        backupCsvManager = new BackupCsvManager(
                employeeRepository,
                entityManager
        );

        csvDirectory = tempDirectory.resolve("csv");
        logDirectory = tempDirectory.resolve("log");

        ReflectionTestUtils.setField(
                backupCsvManager,
                "csvPath",
                csvDirectory.toString()
        );

        ReflectionTestUtils.setField(
                backupCsvManager,
                "logPath",
                logDirectory.toString()
        );

        historyDto = new BackupResponseDto(
                1L,
                "system",
                Instant.parse("2026-12-12T00:00:00Z"),
                null,
                BackupHistoryStatus.IN_PROGRESS,
                null
        );

        when(employeeRepository.streamAllBy())
                .thenAnswer(invocation -> Stream.empty());
    }

    @Test
    @DisplayName("동일한 시간에 생성된 CSV 파일의 이름은 중복되지 않는다")
    void createCsvFileWithUniqueName() {
        // Given
        BackupResponseDto sameHistory = historyDto;

        // When
        Path firstFile =
                backupCsvManager.createCsvFile(sameHistory);

        Path secondFile =
                backupCsvManager.createCsvFile(sameHistory);

        // Then
        assertThat(firstFile).isNotEqualTo(secondFile);
        assertThat(firstFile).exists();
        assertThat(secondFile).exists();

        assertThat(firstFile.getFileName().toString())
                .endsWith(".csv");

        assertThat(secondFile.getFileName().toString())
                .endsWith(".csv");
    }

    @Test
    @DisplayName("동일한 시간에 생성된 오류 로그 파일의 이름은 중복되지 않는다")
    void createErrorLogFileWithUniqueName() {
        // Given
        RuntimeException cause =
                new RuntimeException("Backup failed");

        // When
        Path firstFile =
                backupCsvManager.createErrorLogFile(
                        historyDto,
                        cause
                );

        Path secondFile =
                backupCsvManager.createErrorLogFile(
                        historyDto,
                        cause
                );

        // Then
        assertThat(firstFile).isNotEqualTo(secondFile);
        assertThat(firstFile).exists();
        assertThat(secondFile).exists();

        assertThat(firstFile.getFileName().toString())
                .endsWith(".log");

        assertThat(secondFile.getFileName().toString())
                .endsWith(".log");
    }

    @Test
    @DisplayName("CSV 파일은 설정된 저장 경로에 생성된다")
    void createCsvFileInConfiguredDirectory() {
        // Given
        Path expectedDirectory = csvDirectory;

        // When
        Path csvFile =
                backupCsvManager.createCsvFile(historyDto);

        // Then
        assertThat(csvFile.getParent())
                .isEqualTo(expectedDirectory);

        assertThat(csvFile).exists();
    }

    @Test
    @DisplayName("오류 로그 파일은 설정된 저장 경로에 생성된다")
    void createErrorLogFileInConfiguredDirectory() {
        // Given
        RuntimeException cause =
                new RuntimeException("Backup failed");

        // When
        Path logFile =
                backupCsvManager.createErrorLogFile(
                        historyDto,
                        cause
                );

        // Then
        assertThat(logFile.getParent())
                .isEqualTo(logDirectory);

        assertThat(logFile).exists();
    }

    @Test
    @DisplayName("CSV 생성 실패 시 최초 발생 예외를 cause로 보존한다")
    void preserveOriginalExceptionCause() {
        // Given
        RuntimeException cause =
                new RuntimeException("Employee query failed");

        when(employeeRepository.streamAllBy())
                .thenThrow(cause);

        // When & Then
        assertThatThrownBy(
                () -> backupCsvManager.createCsvFile(historyDto)
        )
                .isInstanceOfSatisfying(
                        BusinessLogicException.class,
                        exception -> {
                            assertThat(exception.getExceptionCode())
                                    .isEqualTo(
                                            ExceptionCode.BACKUP_FILE_CREATE_FAILED
                                    );

                            assertThat(exception.getCause())
                                    .isSameAs(cause);

                            assertThat(exception.getSuppressed())
                                    .isEmpty();
                        }
                );
    }

    @Test
    @DisplayName("CSV 생성 실패 시 불완전한 임시 파일을 삭제한다")
    void deleteTemporaryCsvFileOnFailure() throws IOException {
        // Given
        when(employeeRepository.streamAllBy())
                .thenThrow(
                        new RuntimeException("Employee query failed")
                );

        // When
        assertThatThrownBy(
                () -> backupCsvManager.createCsvFile(historyDto)
        )
                .isInstanceOf(BusinessLogicException.class);

        // Then
        assertThat(csvDirectory).exists();

        try (Stream<Path> files = Files.list(csvDirectory)) {
            assertThat(files.count()).isZero();
        }
    }
}