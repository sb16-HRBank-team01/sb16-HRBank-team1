package discodeit.hrbank.demo.domain.backup.dto;

import java.time.Instant;

import discodeit.hrbank.demo.domain.backup.entity.BackupHistoryStatus;

public record BackupResponseDto(
        Long id,
        String worker,
        Instant startedAt,
        Instant endedAt,
        BackupHistoryStatus status,
        Long fileId
) {
}