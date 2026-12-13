package discodeit.hrbank.demo.domain.employee.repository;

import discodeit.hrbank.demo.domain.employee.dto.EmployeeSearchRequestDto;
import discodeit.hrbank.demo.domain.employee.entity.Employee;
import discodeit.hrbank.demo.domain.employee.entity.EmployeeStatus;

import java.time.LocalDate;
import java.util.List;

public interface EmployeeQueryRepository {

    long countEmployees(EmployeeStatus status, LocalDate fromDate, LocalDate toDate);

    List<Employee> findBySearchCondition(
            EmployeeSearchRequestDto request
    );

    long countBySearchCondition(
            EmployeeSearchRequestDto request
    );
}
