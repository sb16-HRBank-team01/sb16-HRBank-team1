package discodeit.hrbank.demo.domain.employee.dto;

import java.time.LocalDate;

import discodeit.hrbank.demo.domain.employee.entity.EmployeeStatus;

public record EmployeeResponseDto(
        Long id,
        String name,
        String email,
        String employeeNumber,
        Long departmentId,
        String departmentName,
        String position,
        LocalDate hireDate,
        EmployeeStatus status,
        Long profileImageId
) {
}
