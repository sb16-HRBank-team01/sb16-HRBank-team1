package discodeit.hrbank.demo.domain.employee.dto;

import java.time.LocalDate;

import discodeit.hrbank.demo.domain.employee.entity.EmployeeStatus;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;

public record EmployeeUpdateRequestDto(
        @Pattern(regexp = "(?s).*\\S.*", message = "Name must not be blank.")
        String name,

        @Email(message = "Invalid email format.")
        @Pattern(regexp = "(?s).*\\S.*", message = "Email must not be blank.")
        String email,

        @Positive(message = "Department ID must be positive.")
        Long departmentId,

        @Pattern(regexp = "(?s).*\\S.*", message = "Position must not be blank.")
        String position,

        LocalDate hireDate,

        EmployeeStatus status,

        String memo
) {
}