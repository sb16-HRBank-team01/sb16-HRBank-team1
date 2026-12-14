package discodeit.hrbank.demo.domain.employee.repository.projection;

import discodeit.hrbank.demo.domain.employee.entity.EmployeeStatus;
import java.time.Instant;
import java.time.LocalDate;

public record EmployeeStatisticsProjection(String employeeNumber, LocalDate hireDate,
                                           EmployeeStatus status, Instant createdAt) {
}