package discodeit.hrbank.demo.domain.backup.dto;

import discodeit.hrbank.demo.domain.backup.entity.BackupHistoryStatus;

import java.time.Instant;

public record BackupDto(
        Long id,
        String worker,
        Instant startedAt,
        Instant endedAt,
        BackupHistoryStatus status,
        Long fileId
) {
}