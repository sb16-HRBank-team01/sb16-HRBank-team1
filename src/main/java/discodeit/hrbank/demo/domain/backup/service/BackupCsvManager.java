package discodeit.hrbank.demo.domain.backup.service;

import discodeit.hrbank.demo.domain.backup.dto.BackupHistoryDto;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

@Component
@RequiredArgsConstructor
public class BackupCsvManager {
    private static final DateTimeFormatter FILE_TIMESTAMP_FORMATTER =
            DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss").withZone(ZoneId.of("Asia/Seoul"));

    @Transactional(readOnly = true)
    public Path exportCsv(BackupHistoryDto historyDto) {
        try {
            return Files.createTempFile(createBackupFileName(historyDto.worker(), historyDto.startedAtFrom()), "csv");
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    private String createBackupFileName(String worker, Instant startedAtFrom) {
        String backupType = "system".equalsIgnoreCase(worker) ? "auto" : "manual";
        String timestamp = FILE_TIMESTAMP_FORMATTER.format(startedAtFrom);

        return String.format("employee_backup_%s_%s.csv", backupType, timestamp);
    }
}
