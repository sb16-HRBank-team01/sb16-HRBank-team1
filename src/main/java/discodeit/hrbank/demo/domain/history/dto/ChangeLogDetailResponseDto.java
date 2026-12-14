package discodeit.hrbank.demo.domain.history.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.List;

public record ChangeLogDetailResponseDto(Long id,

                                         @Schema(example = "UPDATED") String type,

                                         @Schema(example = "EMP-2026-001") String employeeNumber,

                                         @Schema(example = "김코드") String employeeName,

                                         Long profileImageId,

                                         @Schema(example = "직함 변경에 따른 수정") String memo,

                                         @Schema(example = "127.0.0.1") String ipAddress,

                                         Instant at,

                                         List<DiffResponseDto> diffs) {
}
