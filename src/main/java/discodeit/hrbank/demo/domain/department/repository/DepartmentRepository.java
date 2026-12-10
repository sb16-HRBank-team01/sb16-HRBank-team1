package discodeit.hrbank.demo.domain.department.repository;

import discodeit.hrbank.demo.domain.department.entity.Department;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface DepartmentRepository extends JpaRepository<Department, Long> {

    boolean existsByName(String name);

    @Query("""
            SELECT COUNT(d)
            FROM Department d
            WHERE (:keyword IS NULL
                OR LOWER(d.name) LIKE LOWER(CONCAT('%', :keyword, '%'))
                OR LOWER(d.description) LIKE LOWER(CONCAT('%', :keyword, '%')))
            """)
    long countByKeyword(@Param("keyword") String keyword);
}