package discodeit.hrbank.demo.domain.backup.service;

import discodeit.hrbank.demo.domain.backup.dto.BackupResponseDto;
import discodeit.hrbank.demo.domain.backup.entity.BackupHistoryStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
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

    @Scheduled(fixedRateString = "${scheduler.backup.rate:PT1H}")
    public BackupResponseDto runBatchBackup() {
        return runBackup("system");
    }

    public BackupResponseDto runBackup(String worker) {
        BackupResponseDto historyDto = this.backupHistoryService.createBackupHistory(worker);
        if (BackupHistoryStatus.SKIPPED.getLabel().equals(historyDto.status())) {
            return historyDto;
        }

        Path csvFilePath = null;
        try {
            csvFilePath = this.backupCsvManager.exportCsv(historyDto);

            // 임시 백업 파일 ID
            Long backupFileId = 1L;
            return this.backupHistoryService.updateToCompleted(historyDto.id(), backupFileId);

        } catch (Exception e) {
            // 작성 중인 백업 파일 삭제
            if (csvFilePath != null) {
                try {
                    Files.deleteIfExists(csvFilePath);
                } catch (IOException ex) {
                    throw new RuntimeException(ex);
                }
            }

            csvFilePath = createErrorLogFile();
            // 임시 로그 파일 ID
            Long errorLogFileId = 1L;
            this.backupHistoryService.updateToFailed(historyDto.id(), errorLogFileId);
            throw e;
        }
    }

    // TODO: 에러 로그 파일 저장
    private Path createErrorLogFile() {
        return Path.of("");
    }
}
