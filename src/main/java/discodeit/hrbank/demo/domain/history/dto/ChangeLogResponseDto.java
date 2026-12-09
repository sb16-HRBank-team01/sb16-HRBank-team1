package discodeit.hrbank.demo.domain.history.dto;

import java.time.Instant;

public record ChangeLogResponseDto(
        Long id,
        String type,
        String employeeNumber,
        String memo,
        String ipAddress,
        Instant at
) {
}
