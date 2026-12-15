package discodeit.hrbank.demo.domain.employee.event;

import discodeit.hrbank.demo.domain.employee.entity.EmployeeStatus;

import java.time.LocalDate;

// A null previous date indicates registration, a null new date indicates deletion.
public record EmployeeHireDateChanged(String employeeNumber, LocalDate previousHireDate,
                                      LocalDate hireDate, EmployeeStatus status) {
}
