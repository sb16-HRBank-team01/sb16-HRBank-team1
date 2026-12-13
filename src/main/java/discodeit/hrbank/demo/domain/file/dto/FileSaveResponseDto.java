package discodeit.hrbank.demo.domain.file.dto;

import java.time.Instant;

import io.swagger.v3.oas.annotations.media.Schema;

public record FileSaveResponseDto(
        Long id,

        @Schema(example = "employee_backup_20261207.csv")
        String fileName,

        @Schema(example = "text/csv")
        String fileType,

        Long size,

        Instant createdAt
) {
}