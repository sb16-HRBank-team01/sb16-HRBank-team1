package discodeit.hrbank.demo.domain.backup.service;

import discodeit.hrbank.demo.domain.backup.dto.BackupResponseDto;
import discodeit.hrbank.demo.domain.employee.entity.Employee;
import discodeit.hrbank.demo.domain.employee.repository.EmployeeRepository;
import discodeit.hrbank.demo.global.exception.BusinessLogicException;
import discodeit.hrbank.demo.global.exception.ExceptionCode;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.io.BufferedWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Iterator;
import java.util.UUID;
import java.util.stream.Stream;

@Slf4j
@Component
@RequiredArgsConstructor
public class BackupCsvManager {

    private static final DateTimeFormatter FILE_TIMESTAMP_FORMATTER =
            DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")
                    .withZone(ZoneId.of("Asia/Seoul"));

    private final EmployeeRepository employeeRepository;
    private final EntityManager em;

    @Value("${hrbank.backup.csv-path}")
    private String csvPath;

    @Value("${hrbank.backup.log-path}")
    private String logPath;

    @Transactional(readOnly = true)
    public Path createCsvFile(BackupResponseDto historyDto) {
        String fileName = createBackupFileName(
                historyDto.worker(),
                historyDto.startedAt()
        );

        Path tempFile = null;

        try {
            Path baseDir = Paths.get(csvPath);
            Files.createDirectories(baseDir);

            tempFile = Files.createFile(baseDir.resolve(fileName));

            try (Stream<Employee> employeeStream = employeeRepository.streamAllBy();
                 BufferedWriter writer = Files.newBufferedWriter(
                         tempFile, StandardCharsets.UTF_8)) {

                writer.write("ID,사번,이름,이메일,부서,직급,입사일,상태,프로필ID,생성일,수정일");
                writer.newLine();

                Iterator<Employee> iterator = employeeStream.iterator();
                int count = 0;

                while (iterator.hasNext()) {
                    Employee emp = iterator.next();
                    writer.write(toCsvLine(emp));
                    writer.newLine();

                    if (++count % 1000 == 0) {
                        writer.flush();
                        em.clear();
                    }
                }

                writer.flush();
            }

            return tempFile;

        } catch (IOException | RuntimeException e) {
            throw handleFileCreationFailure(
                    tempFile,
                    e,
                    ExceptionCode.BACKUP_FILE_CREATE_FAILED
            );
        }
    }

    public Path createErrorLogFile(
            BackupResponseDto backupDto,
            Exception exception
    ) {
        String fileName = createErrorLogName(
                backupDto.worker(),
                backupDto.startedAt()
        );

        Path tempFile = null;

        try {
            Path baseDir = Paths.get(logPath);
            Files.createDirectories(baseDir);

            tempFile = Files.createFile(baseDir.resolve(fileName));

            log.error(
                    "[백업 실패] historyId={}, worker={}, startedAt={}",
                    backupDto.id(),
                    backupDto.worker(),
                    backupDto.startedAt(),
                    exception
            );

            String logContent = createErrorLogContent(
                    backupDto,
                    exception
            );

            Files.writeString(
                    tempFile,
                    logContent,
                    StandardCharsets.UTF_8
            );

            return tempFile;

        } catch (IOException | RuntimeException e) {
            throw handleFileCreationFailure(
                    tempFile,
                    e,
                    ExceptionCode.BACKUP_ERROR_LOG_CREATE_FAILED
            );
        }
    }

    private BusinessLogicException handleFileCreationFailure(
            Path tempFile,
            Exception cause,
            ExceptionCode exceptionCode
    ) {
        BusinessLogicException exception =
                new BusinessLogicException(exceptionCode);

        exception.addSuppressed(cause);

        if (tempFile != null) {
            try {
                Files.deleteIfExists(tempFile);

            } catch (IOException | RuntimeException cleanupException) {
                BusinessLogicException deleteException =
                        new BusinessLogicException(
                                ExceptionCode.BACKUP_TEMP_FILE_DELETE_FAILED
                        );

                deleteException.addSuppressed(exception);
                deleteException.addSuppressed(cleanupException);

                log.error(
                        "Failed to delete temporary backup file: {}",
                        tempFile,
                        cleanupException
                );

                return deleteException;
            }
        }

        return exception;
    }

    private String createBackupFileName(
            String worker,
            Instant startedAtFrom
    ) {
        String backupType =
                "system".equalsIgnoreCase(worker) ? "batch" : "manual";

        String timestamp =
                FILE_TIMESTAMP_FORMATTER.format(startedAtFrom);

        return String.format(
                "hrbank_backup_%s_%s_%s.csv",
                backupType,
                timestamp,
                UUID.randomUUID()
        );
    }

    private String createErrorLogName(
            String worker,
            Instant startedAtFrom
    ) {
        String backupType =
                "system".equalsIgnoreCase(worker) ? "batch" : "manual";

        String timestamp =
                FILE_TIMESTAMP_FORMATTER.format(startedAtFrom);

        return String.format(
                "hrbank_backup_error_%s_%s_%s.log",
                backupType,
                timestamp,
                UUID.randomUUID()
        );
    }

    private String toCsvLine(Employee emp) {
        return String.join(",",
                String.valueOf(emp.getId()),
                emp.getEmployeeNumber(),
                emp.getName(),
                emp.getEmail(),
                emp.getDepartment().getName(),
                emp.getPosition(),
                emp.getHireDate().toString(),
                emp.getStatus().name(),
                emp.getProfileImage() != null
                        ? emp.getProfileImage().getId().toString()
                        : null,
                emp.getCreatedAt().toString(),
                emp.getUpdatedAt().toString()
        );
    }

    private String createErrorLogContent(
            BackupResponseDto backupDto,
            Exception exception
    ) {
        StringWriter sw = new StringWriter();
        exception.printStackTrace(new PrintWriter(sw));

        String stackTrace = sw.toString();

        String startedAtStr = backupDto.startedAt() != null
                ? FILE_TIMESTAMP_FORMATTER.format(backupDto.startedAt())
                : "null";

        String errorTimeStr =
                FILE_TIMESTAMP_FORMATTER.format(Instant.now());

        String backupType =
                "system".equals(backupDto.worker()) ? "Batch" : "Manual";

        return """
                ============================================================
                [BACKUP ERROR REPORT]
                History ID     : %d
                Backup Type    : %s
                Worker         : %s
                Started At     : %s
                Error Time     : %s
                Exception Type : %s
                Error Message  : %s
                ============================================================
                [STACK TRACE]
                %s
                """.formatted(
                backupDto.id(),
                backupType,
                backupDto.worker(),
                startedAtStr,
                errorTimeStr,
                exception.getClass().getName(),
                exception.getMessage() != null
                        ? exception.getMessage()
                        : "No message",
                stackTrace
        );
    }
}