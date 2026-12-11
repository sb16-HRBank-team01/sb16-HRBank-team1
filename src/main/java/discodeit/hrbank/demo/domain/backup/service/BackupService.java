package discodeit.hrbank.demo.domain.backup.service;

import discodeit.hrbank.demo.domain.backup.dto.BackupResponseDto;
import discodeit.hrbank.demo.domain.backup.entity.BackupHistoryStatus;
import discodeit.hrbank.demo.global.exception.BusinessLogicException;
import discodeit.hrbank.demo.global.exception.ExceptionCode;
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

    //    @Scheduled(fixedRateString = "${scheduler.backup.rate:PT1H}")
    public void runBatchBackup() {
        runBackup("system");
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
            BusinessLogicException deleteException = null;

            if (filePath != null) {
                try {
                    Files.deleteIfExists(filePath);
                } catch (IOException ioException) {
                    deleteException = new BusinessLogicException(ExceptionCode.BACKUP_TEMP_FILE_DELETE_FAILED);
                    deleteException.addSuppressed(ioException);
                }
            }

            filePath = this.backupCsvManager.createErrorLogFile(historyDto, e);
            BackupResponseDto failedDto = this.backupHistoryService.updateToFailed(historyDto.id(), filePath);

            if (deleteException != null) {
                throw deleteException;
            }

            return failedDto;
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