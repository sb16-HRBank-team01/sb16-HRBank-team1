package discodeit.hrbank.demo.domain.backup.service;

import discodeit.hrbank.demo.domain.backup.dto.BackupResponseDto;
import discodeit.hrbank.demo.domain.backup.entity.BackupHistoryStatus;
import discodeit.hrbank.demo.global.exception.BusinessLogicException;
import discodeit.hrbank.demo.global.exception.ExceptionCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

@Service
@RequiredArgsConstructor
public class BackupService {
    private final BackupHistoryService backupHistoryService;
    private final BackupCsvManager backupCsvManager;

    public BackupResponseDto runManualBackup(String remoteAddr) {
        return runBackup(remoteAddr);
    }

    //    @Scheduled(fixedRateString = "${scheduler.backup.rate:PT1H}")
    public BackupResponseDto runBatchBackup() {
        return runBackup("system");
    }

    public BackupResponseDto runBackup(String worker) {
        BackupResponseDto historyDto = this.backupHistoryService.createBackupHistory(worker);
        if (historyDto.status() == BackupHistoryStatus.SKIPPED) {
            return historyDto;
        }

        Path filePath = null;
        try {
            filePath = this.backupCsvManager.createCsvFile(historyDto);
            return this.backupHistoryService.updateToCompleted(historyDto.id(), filePath);

        } catch (RuntimeException e) {
            if (filePath != null) {
                try {
                    Files.deleteIfExists(filePath);
                } catch (IOException ex) {
                    throw new BusinessLogicException(ExceptionCode.BACKUP_TEMP_FILE_DELETE_FAILED);
                }
            }

            filePath = this.backupCsvManager.createErrorLogFile(historyDto, e);
            this.backupHistoryService.updateToFailed(historyDto.id(), filePath);
            return historyDto;
        }
    }
}
