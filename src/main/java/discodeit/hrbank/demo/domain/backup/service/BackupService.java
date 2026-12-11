package discodeit.hrbank.demo.domain.backup.service;

import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import discodeit.hrbank.demo.domain.backup.dto.BackupResponseDto;
import discodeit.hrbank.demo.domain.backup.entity.BackupHistoryStatus;
import discodeit.hrbank.demo.global.exception.BusinessLogicException;
import discodeit.hrbank.demo.global.exception.ExceptionCode;
import lombok.RequiredArgsConstructor;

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
        BackupResponseDto historyDto = backupHistoryService.createBackupHistory(worker);
        if (historyDto.status() == BackupHistoryStatus.SKIPPED) {
            return historyDto;
        }

        Path filePath = null;
        try {
            filePath = backupCsvManager.createCsvFile(historyDto);
            return backupHistoryService.updateToCompleted(historyDto.id(), filePath);

        } catch (RuntimeException e) {
            BusinessLogicException deleteException = null;

            if (filePath != null) {
                try {
                    Files.deleteIfExists(filePath);
                } catch (IOException ioException) {
                    deleteException = new BusinessLogicException(ExceptionCode.BACKUP_TEMP_FILE_DELETE_FAILED);
                    deleteException.addSuppressed(ioException);
                }
            }

            filePath = backupCsvManager.createErrorLogFile(historyDto, e);
            BackupResponseDto failedDto = backupHistoryService.updateToFailed(historyDto.id(), filePath);

            if (deleteException != null) {
                throw deleteException;
            }

            return failedDto;
        }
    }
}
