package discodeit.hrbank.demo.domain.employee.dto;

import java.time.LocalDate;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record EmployeeCreateRequestDto(
        @NotBlank(message = "Name is required.")
        String name,

        @NotBlank(message = "Email is required.")
        @Email(message = "Invalid email format.")
        String email,

        @NotNull(message = "Department ID is required.")
        Long departmentId,

        @NotBlank(message = "Position is required.")
        String position,

        @NotNull(message = "Hire date is required.")
        LocalDate hireDate,

        String memo
) {
}