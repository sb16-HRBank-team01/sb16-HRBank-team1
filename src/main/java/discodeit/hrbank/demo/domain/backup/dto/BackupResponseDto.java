package discodeit.hrbank.demo.domain.backup.dto;

import java.time.Instant;

public record BackupResponseDto(
        Long id,
        String worker,
        Instant startedAt,
        Instant endedAt,
        String status,
        Long fileId
) {
}