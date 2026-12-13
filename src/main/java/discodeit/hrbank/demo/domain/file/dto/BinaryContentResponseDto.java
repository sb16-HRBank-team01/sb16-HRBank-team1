package discodeit.hrbank.demo.domain.file.dto;

import io.swagger.v3.oas.annotations.media.Schema;

public record BinaryContentResponseDto(Long id,

                                       @Schema(example = "employee_backup_20261207.csv") String fileName,

                                       @Schema(example = "text/csv") String fileType,

                                       Long size,

                                       @Schema(example = "/storage/backups/employee_backup_20261207.csv") String storagePath) {
}
