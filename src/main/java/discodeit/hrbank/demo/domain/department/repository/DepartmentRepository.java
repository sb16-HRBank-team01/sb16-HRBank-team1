package discodeit.hrbank.demo.domain.department.repository;

import discodeit.hrbank.demo.domain.department.entity.Department;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface DepartmentRepository extends JpaRepository<Department, Long> {

    boolean existsByName(String name);

    boolean existsByNameAndIdNot(String name, Long id);

    @Query(value = "SELECT COUNT(*) FROM employees WHERE department_id = :departmentId", nativeQuery = true)
    long countEmployeesByDepartmentId(@Param("departmentId") Long departmentId);

    @Query("""
            SELECT COUNT(d)
            FROM Department d
            WHERE (CAST(:keyword AS String) IS NULL
                OR LOWER(d.name) LIKE LOWER(CONCAT('%', CAST(:keyword AS String), '%'))
                OR LOWER(d.description) LIKE LOWER(CONCAT('%', CAST(:keyword AS String), '%')))
            """)
    long countByKeyword(@Param("keyword") String keyword);

    @Query("""
            SELECT d
            FROM Department d
            WHERE (CAST(:keyword AS String) IS NULL
                OR LOWER(d.name) LIKE LOWER(CONCAT('%', CAST(:keyword AS String), '%'))
                OR LOWER(d.description) LIKE LOWER(CONCAT('%', CAST(:keyword AS String), '%')))
            AND (CAST(:cursor AS String) IS NULL
                OR d.name > :cursor
                OR (d.name = :cursor AND d.id > :idAfter))
            ORDER BY d.name ASC, d.id ASC
            """)
    List<Department> findByNameAsc(@Param("keyword") String keyword, @Param("cursor") String cursor,
                                   @Param("idAfter") Long idAfter, Pageable pageable);

    @Query("""
            SELECT d
            FROM Department d
            WHERE (CAST(:keyword AS String) IS NULL
                OR LOWER(d.name) LIKE LOWER(CONCAT('%', CAST(:keyword AS String), '%'))
                OR LOWER(d.description) LIKE LOWER(CONCAT('%', CAST(:keyword AS String), '%')))
            AND (CAST(:cursor AS String) IS NULL
                OR d.name < :cursor
                OR (d.name = :cursor AND d.id < :idAfter))
            ORDER BY d.name DESC, d.id DESC
            """)
    List<Department> findByNameDesc(@Param("keyword") String keyword,
                                    @Param("cursor") String cursor, @Param("idAfter") Long idAfter,
                                    Pageable pageable);

    @Query("""
            SELECT d
            FROM Department d
            WHERE (CAST(:keyword AS String) IS NULL
                OR LOWER(d.name) LIKE LOWER(CONCAT('%', CAST(:keyword AS String), '%'))
                OR LOWER(d.description) LIKE LOWER(CONCAT('%', CAST(:keyword AS String), '%')))
            AND (CAST(:cursor AS LocalDate) IS NULL
                OR d.establishedDate > :cursor
                OR (d.establishedDate = :cursor AND d.id > :idAfter))
            ORDER BY d.establishedDate ASC, d.id ASC
            """)
    List<Department> findByEstablishedDateAsc(@Param("keyword") String keyword,
                                              @Param("cursor") LocalDate cursor,
                                              @Param("idAfter") Long idAfter, Pageable pageable);

    @Query("""
            SELECT d
            FROM Department d
            WHERE (CAST(:keyword AS String) IS NULL
                OR LOWER(d.name) LIKE LOWER(CONCAT('%', CAST(:keyword AS String), '%'))
                OR LOWER(d.description) LIKE LOWER(CONCAT('%', CAST(:keyword AS String), '%')))
            AND (CAST(:cursor AS LocalDate) IS NULL
                OR d.establishedDate < :cursor
                OR (d.establishedDate = :cursor AND d.id < :idAfter))
            ORDER BY d.establishedDate DESC, d.id DESC
            """)
    List<Department> findByEstablishedDateDesc(@Param("keyword") String keyword,
                                               @Param("cursor") LocalDate cursor,
                                               @Param("idAfter") Long idAfter, Pageable pageable);

    @Query("""
            SELECT e.department.id, COUNT(e)
            FROM Employee e
            WHERE e.department.id IN :departmentIds
            GROUP BY e.department.id
            """)
    List<Object[]> countEmployeesByDepartmentIds(@Param("departmentIds") List<Long> departmentIds);
}