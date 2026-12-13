package discodeit.hrbank.demo.domain.backup.dto;

import java.time.Instant;

import discodeit.hrbank.demo.domain.backup.entity.BackupHistoryStatus;
import io.swagger.v3.oas.annotations.media.Schema;

public record BackupResponseDto(
        Long id,

        @Schema(example = "system")
        String worker,

        Instant startedAt,

        Instant endedAt,

        BackupHistoryStatus status,

        Long fileId
) {
}