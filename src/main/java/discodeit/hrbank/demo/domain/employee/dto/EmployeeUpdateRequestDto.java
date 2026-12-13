package discodeit.hrbank.demo.domain.employee.dto;

import discodeit.hrbank.demo.domain.employee.entity.EmployeeStatus;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;

import java.time.LocalDate;

public record EmployeeUpdateRequestDto(
        @Pattern(regexp = "(?s).*\\S.*", message = "이름은 비어 있을 수 없습니다.")
        String name,

        @Email(message = "이메일 형식이 올바르지 않습니다.")
        @Pattern(regexp = "(?s).*\\S.*", message = "이메일은 비어 있을 수 없습니다.")
        String email,

        @Positive(message = "부서 ID는 양수여야 합니다.")
        Long departmentId,

        @Pattern(regexp = "(?s).*\\S.*", message = "직급은 비어 있을 수 없습니다.")
        String position,

        LocalDate hireDate,

        EmployeeStatus status,

        String memo
) {
}