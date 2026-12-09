package discodeit.hrbank.demo.domain.department.repository;

import discodeit.hrbank.demo.domain.department.entity.Department;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface DepartmentRepository extends JpaRepository<Department, Long> {

    boolean existsByName(String name);

    boolean existsByNameAndIdNot(String name, Long id);

    @Query(value = "SELECT COUNT(*) FROM employees WHERE department_id = :departmentId",
            nativeQuery = true)
    long countEmployeesByDepartmentId(@Param("departmentId") Long departmentId);
}