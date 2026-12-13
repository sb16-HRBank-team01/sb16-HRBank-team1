package discodeit.hrbank.demo.domain.department.repository;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

import discodeit.hrbank.demo.domain.department.entity.Department;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(properties = {
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.sql.init.mode=never",
        "spring.datasource.url=jdbc:h2:mem:department-delete-test;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password="
})
@Transactional
class DepartmentDeleteRepositoryTest {

    @Autowired
    private DepartmentRepository departmentRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    @DisplayName("소속 직원이 없는 부서는 정상적으로 삭제된다")
    void deleteDepartmentSuccess() {
        // Given: 소속 직원이 없는 부서 생성
        Department department = createDepartment();

        Long id = department.getId();

        assertEquals(
                0L,
                departmentRepository.countEmployeesByDepartmentId(id)
        );

        // When: 부서 삭제
        departmentRepository.delete(department);
        departmentRepository.flush();

        // Then: 삭제된 부서가 조회되지 않는지 확인
        assertFalse(departmentRepository.existsById(id));
        assertTrue(departmentRepository.findById(id).isEmpty());
    }

    @Test
    @DisplayName("부서에 소속된 직원 수를 정확하게 조회한다")
    void countEmployeesSuccess() {
        // Given: 부서 및 소속 직원 생성
        Department department = createDepartment();

        insertEmployee(department.getId());

        // When: 부서별 직원 수 조회
        long employeeCount =
                departmentRepository.countEmployeesByDepartmentId(
                        department.getId()
                );

        // Then: 소속 직원 수 확인
        assertEquals(1L, employeeCount);
    }

    @Test
    @DisplayName("소속 직원이 있는 부서는 외래키 제약으로 삭제할 수 없다")
    void deleteDepartmentWithEmployees() {
        // Given: 소속 직원이 존재하는 부서
        Department department = createDepartment();

        insertEmployee(department.getId());

        // When & Then: 강제 삭제 시 외래키 제약 위반 확인
        assertThrows(
                DataIntegrityViolationException.class,
                () -> {
                    departmentRepository.delete(department);
                    departmentRepository.flush();
                }
        );
    }

    private Department createDepartment() {
        return departmentRepository.saveAndFlush(
                new Department(
                        "삭제검증팀",
                        "부서 삭제 테스트",
                        LocalDate.of(2026, 12, 10)
                )
        );
    }

    private void insertEmployee(Long departmentId) {
        jdbcTemplate.update("""
                        INSERT INTO employees (
                            employee_number,
                            name,
                            email,
                            department_id,
                            position,
                            hire_date,
                            status,
                            created_at,
                            updated_at
                        )
                        VALUES (?, ?, ?, ?, ?, ?, ?, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
                        """,
                "TEST-001",
                "테스트직원",
                "delete-test@example.com",
                departmentId,
                "사원",
                LocalDate.of(2026, 12, 10),
                "ACTIVE"
        );
    }
}