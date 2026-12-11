package discodeit.hrbank.demo.domain.backup.service;

import discodeit.hrbank.demo.domain.backup.dto.BackupResponseDto;
import discodeit.hrbank.demo.domain.backup.entity.BackupHistoryStatus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

@Slf4j
@Service
@RequiredArgsConstructor
public class BackupService {

    private final BackupHistoryService backupHistoryService;
    private final BackupCsvManager backupCsvManager;

    public BackupResponseDto runManualBackup(String remoteAddr) {
        return runBackup(remoteAddr);
    }

    //    @Scheduled(fixedRateString = "${scheduler.backup.rate:PT1H}")
    public void runBatchBackup() {
        runBackup("system");
    }

    public BackupResponseDto runBackup(String worker) {
        BackupResponseDto historyDto =
                backupHistoryService.createBackupHistory(worker);

        if (historyDto.status() == BackupHistoryStatus.SKIPPED) {
            return historyDto;
        }

        Path csvFilePath = null;

        try {
            csvFilePath =
                    backupCsvManager.createCsvFile(historyDto);

            return backupHistoryService.updateToCompleted(
                    historyDto.id(),
                    csvFilePath
            );

        } catch (RuntimeException e) {
            deleteTemporaryFile(csvFilePath);
            csvFilePath = null;

            return handleBackupFailure(historyDto, e);

        } finally {
            deleteTemporaryFile(csvFilePath);
        }
    }

    private BackupResponseDto handleBackupFailure(
            BackupResponseDto historyDto,
            RuntimeException cause
    ) {
        Path logFilePath = null;

        try {
            logFilePath =
                    backupCsvManager.createErrorLogFile(
                            historyDto,
                            cause
                    );

            return backupHistoryService.updateToFailed(
                    historyDto.id(),
                    logFilePath
            );

        } catch (RuntimeException e) {
            if (e != cause) {
                e.addSuppressed(cause);
            }

            log.error(
                    "Failed to save backup error log. historyId={}",
                    historyDto.id(),
                    e
            );

            try {
                backupHistoryService.updateToFailedWithoutFile(
                        historyDto.id()
                );

            } catch (RuntimeException statusException) {
                if (statusException != e) {
                    e.addSuppressed(statusException);
                }

                log.error(
                        "Failed to update backup status. historyId={}",
                        historyDto.id(),
                        statusException
                );
            }

            throw e;

        } finally {
            deleteTemporaryFile(logFilePath);
        }
    }

    private void deleteTemporaryFile(Path filePath) {
        if (filePath == null) {
            return;
        }

        try {
            Files.deleteIfExists(filePath);

        } catch (IOException | RuntimeException e) {
            log.error(
                    "Failed to delete temporary backup file: {}",
                    filePath,
                    e
            );
        }
    }
}