package discodeit.hrbank.demo.domain.backup.service;

import discodeit.hrbank.demo.domain.backup.dto.BackupResponseDto;
import discodeit.hrbank.demo.domain.backup.entity.BackupHistoryStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

@Service
@RequiredArgsConstructor
public class BackupService {
    private final BackupHistoryService backupHistoryService;

    public BackupResponseDto runBackup(String remoteAddr) {
        BackupResponseDto historyDto = this.backupHistoryService.createBackupHistory(remoteAddr);
        if (BackupHistoryStatus.SKIPPED.getLabel().equals(historyDto.status())) {
            return historyDto;
        }

        Path csvFilePath = null;
        try {
            csvFilePath = createEmployeeCsvFile();

            // 임시 백업 파일 ID
            // Long backupFileId = this.binaryContentService.save(csvFilePath);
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
            // Long errorLogFileId = this.binaryContentService.save(csvFilePath);
            Long errorLogFileId = 1L;
            this.backupHistoryService.updateToFailed(historyDto.id(), errorLogFileId);
            throw e;
        }
    }

    // TODO: CSV 파일 저장
    private Path createEmployeeCsvFile() {
        return Path.of("");
    }

    // TODO: 에러 로그 파일 저장
    private Path createErrorLogFile() {
        return Path.of("");
    }
}
