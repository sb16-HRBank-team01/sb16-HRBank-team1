package discodeit.hrbank.demo.domain.employee.repository;

import discodeit.hrbank.demo.domain.employee.dto.EmployeeSearchRequestDto;
import discodeit.hrbank.demo.domain.employee.entity.Employee;

import java.util.List;

public interface EmployeeQueryRepository {

    List<Employee> findBySearchCondition(
            EmployeeSearchRequestDto request
    );

    long countBySearchCondition(
            EmployeeSearchRequestDto request
    );
}
