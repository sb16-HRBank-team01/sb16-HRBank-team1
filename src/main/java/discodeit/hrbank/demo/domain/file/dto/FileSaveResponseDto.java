package discodeit.hrbank.demo.domain.file.dto;

import java.time.Instant;

public record FileSaveResponseDto(
        Long id,
        String fileName,
        String fileType,
        Long size,
        Instant createdAt
) {
}