package discodeit.hrbank.demo.domain.backup.dto;

import java.time.Instant;

public record BackupHistoryDto(
        Long id,
        String worker,
        Instant startedAtFrom,
        Instant startedAtTo,
        String status,
        Long fileId
) {
}
