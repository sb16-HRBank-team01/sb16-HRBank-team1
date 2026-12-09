package discodeit.hrbank.demo.domain.history.dto;

import java.time.Instant;
import java.util.List;

public record ChangeLogDetailDto(
        Long id,
        String type,
        String employeeNumber,
        String employeeName,
        Long profileImageId,
        String memo,
        String ipAddress,
        Instant at,
        List<DiffDto> diffs
) {
}
