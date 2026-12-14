package discodeit.hrbank.demo.domain.employee.dto;

import discodeit.hrbank.demo.domain.employee.entity.EmployeeStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;

public record EmployeeResponseDto(Long id,

                                  @Schema(example = "김코드") String name,

                                  @Schema(example = "kimcode1234@codeit.com") String email,

                                  @Schema(example = "EMP-2026-002") String employeeNumber,

                                  Long departmentId,

                                  @Schema(example = "백엔드 개발팀") String departmentName,

                                  @Schema(example = "주니어 개발자") String position,

                                  LocalDate hireDate,

                                  EmployeeStatus status,

                                  Long profileImageId) {
}
