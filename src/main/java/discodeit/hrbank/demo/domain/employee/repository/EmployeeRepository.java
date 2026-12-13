package discodeit.hrbank.demo.domain.employee.repository;

import org.hibernate.jpa.HibernateHints;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.QueryHints;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import discodeit.hrbank.demo.domain.employee.entity.Employee;
import discodeit.hrbank.demo.domain.employee.entity.EmployeeStatus;
import discodeit.hrbank.demo.domain.employee.repository.projection.EmployeeDistributionProjection;
import discodeit.hrbank.demo.domain.employee.repository.projection.EmployeeStatisticsProjection;
import jakarta.persistence.QueryHint;

@Repository
public interface EmployeeRepository extends JpaRepository<Employee, Long>, EmployeeQueryRepository {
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

    @Query("""
            SELECT COUNT(e)
            FROM Employee e
            WHERE e.status IN :statuses
              AND e.hireDate <= :targetDate
            """)
    long countEmployeesByStatusesAndHireDate(
            @Param("statuses") List<EmployeeStatus> statuses,
            @Param("targetDate") LocalDate targetDate
    );

    default List<EmployeeStatisticsProjection> findStatisticsBatch(String cursor, Pageable page) {
        return cursor == null ? findFirstStatisticsBatch(page) : findNextStatisticsBatch(cursor, page);
    }

    @Query("""
            SELECT new discodeit.hrbank.demo.domain.employee.repository.projection.EmployeeStatisticsProjection(
                e.employeeNumber, e.hireDate, e.status, e.createdAt
            )
            FROM Employee e
            ORDER BY e.employeeNumber ASC
            """)
    List<EmployeeStatisticsProjection> findFirstStatisticsBatch(Pageable pageable);

    @Query("""
            SELECT new discodeit.hrbank.demo.domain.employee.repository.projection.EmployeeStatisticsProjection(
                e.employeeNumber,
                e.hireDate,
                e.status,
                e.createdAt
            )
            FROM Employee e
            WHERE e.employeeNumber > :lastEmployeeNumber
            ORDER BY e.employeeNumber ASC
            """)
    List<EmployeeStatisticsProjection> findNextStatisticsBatch(
            @Param("lastEmployeeNumber") String lastEmployeeNumber,
            Pageable pageable
    );

    @Query("""
                SELECT d.name AS groupKey,
                    COUNT(e) AS employeeCount
                FROM Employee e
                JOIN e.department d
                WHERE e.status = :status
                GROUP BY d.name
                ORDER BY COUNT(e) DESC, d.name ASC
            """)
    List<EmployeeDistributionProjection> countByDepartment(
            @Param("status") EmployeeStatus status
    );

    @Query("""
                SELECT e.position AS groupKey,
                    COUNT(e) AS employeeCount
                FROM Employee e
                WHERE e.status = :status
                GROUP BY e.position
                ORDER BY COUNT(e) DESC, e.position ASC
            """)
    List<EmployeeDistributionProjection> countByPosition(
            @Param("status") EmployeeStatus status
    );

    @EntityGraph(attributePaths = {"department"})
    @QueryHints(value = @QueryHint(name = HibernateHints.HINT_FETCH_SIZE, value = "1000"))
    Stream<Employee> streamAllBy();
}
