package discodeit.hrbank.domain.employee.dto;

import discodeit.hrbank.domain.department.entity.EmployeeStatus;

import java.time.LocalDate;

public record EmployeeUpdateRequestDto(
    String name,
    String email,
    Long departmentId,
    String position,
    LocalDate hireDate,
    EmployeeStatus employeeStatus,
    String memo
) {}
