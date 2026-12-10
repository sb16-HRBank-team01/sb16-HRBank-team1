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
        BackupResponseDto historyDto =
                backupHistoryService.createBackupHistory(remoteAddr);

        if (BackupHistoryStatus.SKIPPED.getLabel().equals(historyDto.status())) {
            return historyDto;
        }

        Path csvFilePath = null;

        try {
            csvFilePath = createEmployeeCsvFile();

            Long backupFileId = saveBackupFile(csvFilePath);

            if (backupFileId == null) {
                throw new IllegalStateException("백업 파일 정보가 존재하지 않습니다.");
            }

            return backupHistoryService.updateToCompleted(
                    historyDto.id(),
                    backupFileId
            );

        } catch (RuntimeException e) {
            if (csvFilePath != null) {
                try {
                    Files.deleteIfExists(csvFilePath);
                } catch (IOException | SecurityException ex) {
                    e.addSuppressed(ex);
                }
            }

            try {
                backupHistoryService.updateToFailed(
                        historyDto.id(),
                        null
                );
            } catch (RuntimeException ex) {
                e.addSuppressed(ex);
            }

            throw e;
        }
    }

    // TODO: CSV 생성 기능 병합 후 연동
    private Path createEmployeeCsvFile() {
        throw new UnsupportedOperationException(
                "CSV 생성 기능이 아직 연동되지 않았습니다."
        );
    }

    // TODO: 파일 관리 기능 병합 후 연동
    private Long saveBackupFile(Path csvFilePath) {
        throw new UnsupportedOperationException(
                "파일 저장 기능이 아직 연동되지 않았습니다."
        );
    }
}