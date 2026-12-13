package discodeit.hrbank.demo.domain.file.dto;

import io.swagger.v3.oas.annotations.media.Schema;

public record FileDownloadResponseDto(Long id,

                                      @Schema(example = "employee_backup_20261207.csv") String fileName,

                                      @Schema(example = "text/csv") String fileType,

                                      Long size,

                                      byte[] data) {
}