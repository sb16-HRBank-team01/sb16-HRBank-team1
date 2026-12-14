package discodeit.hrbank.demo.domain.department.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;

public record DepartmentResponseDto(Long id,

                                    @Schema(example = "백엔드 개발팀") String name,

                                    @Schema(example = "핵심 서버 및 API 아키텍처 개발") String description,

                                    LocalDate establishedDate,

                                    Long employeeCount) {
}