package discodeit.hrbank.demo.domain.history.service;

import java.time.LocalDate;

public record EmployeeSnapshot(
        String employeeNumber,
        String name,
        String email,
        String departmentName,
        String position,
        LocalDate hireDate,
        String status,
        Long profileImageId
) {
}
