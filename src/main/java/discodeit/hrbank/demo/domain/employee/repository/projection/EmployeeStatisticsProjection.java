package discodeit.hrbank.demo.domain.employee.repository.projection;

import java.time.Instant;
import java.time.LocalDate;

import discodeit.hrbank.demo.domain.employee.entity.EmployeeStatus;

public record EmployeeStatisticsProjection(
        String employeeNumber,
        LocalDate hireDate,
        EmployeeStatus status,
        Instant createdAt
) {
}