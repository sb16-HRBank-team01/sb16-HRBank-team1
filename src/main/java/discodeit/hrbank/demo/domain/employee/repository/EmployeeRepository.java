package discodeit.hrbank.demo.domain.employee.repository;

import discodeit.hrbank.demo.domain.employee.entity.Employee;
import discodeit.hrbank.demo.domain.employee.entity.EmployeeStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.Optional;

@Repository
public interface EmployeeRepository extends JpaRepository<Employee, Long> {
    Optional<Employee> findByEmail(String email);

    @EntityGraph(attributePaths = {"department"})
    Optional<Employee> findWithDepartmentById(Long id);

    boolean existsByEmailAndIdNot(String email, Long id);

    @Query("""
        SELECT COUNT(e)
        FROM Employee e
        WHERE (:status IS NULL OR e.status = :status)
          AND (:fromDate IS NULL OR e.hireDate >= :fromDate)
          AND e.hireDate <= :toDate
        """)
    long countEmployees(
            @Param("status") EmployeeStatus status,
            @Param("fromDate") LocalDate fromDate,
            @Param("toDate") LocalDate toDate
    );
}
