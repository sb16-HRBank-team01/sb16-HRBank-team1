package discodeit.hrbank.domain.employee.dto;

import discodeit.hrbank.domain.department.entity.EmployeeStatus;
import discodeit.hrbank.domain.file.entity.BinaryContent;

import java.time.LocalDate;
import java.util.UUID;

public record EmployeeResponseDto(
        Long id,
        String name,
        String email,
        String employeeNumber,
        Long departmentId,
        String departmentName,
        String position,
        LocalDate hireDate,
        EmployeeStatus employeeStatus,
        Long profileImageId
) {}
