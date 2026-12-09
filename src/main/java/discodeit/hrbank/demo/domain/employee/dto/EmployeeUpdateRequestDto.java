package discodeit.hrbank.demo.domain.employee.dto;

import discodeit.hrbank.demo.domain.employee.entity.EmployeeStatus;

import java.time.LocalDate;

public record EmployeeUpdateRequestDto(
    String name,
    String email,
    Long departmentId,
    String position,
    LocalDate hireDate,
    EmployeeStatus status,
    String memo
) {}
