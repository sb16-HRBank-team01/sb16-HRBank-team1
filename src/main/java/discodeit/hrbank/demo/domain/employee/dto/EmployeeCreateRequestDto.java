package discodeit.hrbank.demo.domain.employee.dto;

import java.time.LocalDate;

public record EmployeeCreateRequestDto(
        String name,
        String email,
        Long departmentId,
        String position,
        LocalDate hireDate,
        String memo
) {}
