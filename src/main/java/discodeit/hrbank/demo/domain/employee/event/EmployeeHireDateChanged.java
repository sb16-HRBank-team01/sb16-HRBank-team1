package discodeit.hrbank.demo.domain.employee.event;

import discodeit.hrbank.demo.domain.employee.entity.EmployeeStatus;

import java.time.LocalDate;

public record EmployeeHireDateChanged(String employeeNumber, LocalDate previousHireDate,
                                      LocalDate hireDate, EmployeeStatus status) {
}
