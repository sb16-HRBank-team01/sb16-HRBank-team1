package discodeit.hrbank.demo.domain.backup.service;

import discodeit.hrbank.demo.domain.backup.dto.BackupResponseDto;
import discodeit.hrbank.demo.domain.backup.entity.BackupHistoryStatus;
import discodeit.hrbank.demo.domain.file.dto.FileSaveRequestDto;
import discodeit.hrbank.demo.domain.file.service.FileService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;

@Service
@RequiredArgsConstructor
public class BackupService {
    private final BackupHistoryService backupHistoryService;
    private final BackupCsvManager backupCsvManager;
    private final FileService fileService;
    private final PlatformTransactionManager transactionManager;

    public BackupResponseDto runManualBackup(String remoteAddr) {
        return runBackup(remoteAddr);
    }

    public BackupResponseDto runBatchBackup() {
        return runBackup("system");
    }

    public BackupResponseDto runBackup(String worker) {
        BackupResponseDto historyDto =
                this.backupHistoryService.createBackupHistory(worker);

        if (BackupHistoryStatus.SKIPPED.getLabel().equals(historyDto.status())) {
            return historyDto;
        }

        Path csvFilePath = null;

        try {
            csvFilePath = this.backupCsvManager.exportCsv(historyDto);

            return completeBackup(historyDto.id(), csvFilePath);

        } catch (Exception e) {
            if (csvFilePath != null) {
                try {
                    Files.deleteIfExists(csvFilePath);
                } catch (IOException | SecurityException ex) {
                    e.addSuppressed(ex);
                }
            }

            csvFilePath = this.backupCsvManager.createErrorLogFile(historyDto, e);

            // 임시 로그 파일 ID
            Long errorLogFileId = 1L;

            this.backupHistoryService.updateToFailed(
                    historyDto.id(),
                    errorLogFileId
            );

            throw e;
        }
    }

    private BackupResponseDto completeBackup(
            Long backupHistoryId,
            Path csvFilePath
    ) {
        FileSaveRequestDto request;

        try {
            request = new FileSaveRequestDto(
                    csvFilePath.getFileName().toString(),
                    "text/csv",
                    Files.readAllBytes(csvFilePath)
            );
        } catch (IOException e) {
            throw new UncheckedIOException("백업 파일 읽기에 실패했습니다.", e);
        }

        TransactionTemplate transactionTemplate =
                new TransactionTemplate(transactionManager);

        return transactionTemplate.execute(status -> {
            Long backupFileId = fileService.save(request).id();

            try {
                Files.deleteIfExists(csvFilePath);
            } catch (IOException e) {
                throw new UncheckedIOException("임시 CSV 파일 삭제에 실패했습니다.", e);
            }

            return backupHistoryService.updateToCompleted(
                    backupHistoryId,
                    backupFileId
            );
        });
    }
}