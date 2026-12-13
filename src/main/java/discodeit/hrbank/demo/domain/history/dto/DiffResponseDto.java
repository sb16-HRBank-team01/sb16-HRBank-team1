package discodeit.hrbank.demo.domain.history.dto;

import io.swagger.v3.oas.annotations.media.Schema;

public record DiffResponseDto(@Schema(example = "직함") String propertyName,

                              @Schema(example = "사원") String before,

                              @Schema(example = "대리") String after) {
}
