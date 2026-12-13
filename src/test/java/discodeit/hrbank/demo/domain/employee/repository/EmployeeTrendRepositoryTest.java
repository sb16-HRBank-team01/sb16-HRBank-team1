package discodeit.hrbank.demo.domain.employee.repository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

import discodeit.hrbank.demo.domain.department.entity.Department;
import discodeit.hrbank.demo.domain.department.repository.DepartmentRepository;
import discodeit.hrbank.demo.domain.employee.entity.Employee;
import discodeit.hrbank.demo.domain.employee.entity.EmployeeStatus;
import jakarta.persistence.EntityManager;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:employee-trend-test;MODE=PostgreSQL",
        "spring.sql.init.mode=never",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@Transactional
class EmployeeTrendRepositoryTest {

    private static final LocalDate TARGET_DATE =
            LocalDate.of(2026, 12, 13);

    private static final List<EmployeeStatus> COUNTABLE_STATUSES =
            List.of(
                    EmployeeStatus.ACTIVE,
                    EmployeeStatus.ON_LEAVE
            );

    @Autowired
    private EmployeeRepository employeeRepository;

    @Autowired
    private DepartmentRepository departmentRepository;

    @Autowired
    private EntityManager entityManager;

    private Department department;

    @BeforeEach
    void setUp() {
        department = departmentRepository.save(
                new Department(
                        "개발팀",
                        "소프트웨어 개발",
                        LocalDate.of(2020, 1, 1)
                )
        );
    }

    @Test
    @DisplayName("재직자와 휴직자를 모두 집계한다")
    void countEmployeesIncludesActiveAndOnLeave() {

        saveEmployee(
                "김재직",
                "active@test.com",
                TARGET_DATE.minusMonths(3),
                EmployeeStatus.ACTIVE
        );

        saveEmployee(
                "이휴직",
                "leave@test.com",
                TARGET_DATE.minusMonths(2),
                EmployeeStatus.ON_LEAVE
        );

        flushAndClear();

        long count = employeeRepository
                .countEmployeesByStatusesAndHireDate(
                        COUNTABLE_STATUSES,
                        TARGET_DATE
                );

        assertThat(count).isEqualTo(2L);
    }

    @Test
    @DisplayName("퇴사자는 직원 수 집계에서 제외한다")
    void countEmployeesExcludesResigned() {

        saveEmployee(
                "박퇴사",
                "resigned@test.com",
                TARGET_DATE.minusYears(1),
                EmployeeStatus.RESIGNED
        );

        flushAndClear();

        long count = employeeRepository
                .countEmployeesByStatusesAndHireDate(
                        COUNTABLE_STATUSES,
                        TARGET_DATE
                );

        assertThat(count).isZero();
    }

    @Test
    @DisplayName("기준일 이후 입사 예정자는 집계에서 제외한다")
    void countEmployeesExcludesFutureHireDate() {

        saveEmployee(
                "김예정",
                "future@test.com",
                TARGET_DATE.plusDays(1),
                EmployeeStatus.ACTIVE
        );

        flushAndClear();

        long count = employeeRepository
                .countEmployeesByStatusesAndHireDate(
                        COUNTABLE_STATUSES,
                        TARGET_DATE
                );

        assertThat(count).isZero();
    }

    @Test
    @DisplayName("기준일 당일에 입사한 직원은 집계에 포함한다")
    void countEmployeesIncludesTargetDate() {

        saveEmployee(
                "이당일",
                "today@test.com",
                TARGET_DATE,
                EmployeeStatus.ACTIVE
        );

        flushAndClear();

        long count = employeeRepository
                .countEmployeesByStatusesAndHireDate(
                        COUNTABLE_STATUSES,
                        TARGET_DATE
                );

        assertThat(count).isEqualTo(1L);
    }

    @Test
    @DisplayName("직원이 존재하지 않으면 0을 반환한다")
    void countEmployeesReturnsZeroWhenEmpty() {

        long count = employeeRepository
                .countEmployeesByStatusesAndHireDate(
                        COUNTABLE_STATUSES,
                        TARGET_DATE
                );

        assertThat(count).isZero();
    }

    @Test
    @DisplayName("삭제된 직원은 집계에서 제외한다")
    void countEmployeesExcludesDeletedEmployee() {

        Employee employee = saveEmployee(
                "최삭제",
                "deleted@test.com",
                TARGET_DATE.minusMonths(1),
                EmployeeStatus.ACTIVE
        );

        employeeRepository.delete(employee);

        flushAndClear();

        long count = employeeRepository
                .countEmployeesByStatusesAndHireDate(
                        COUNTABLE_STATUSES,
                        TARGET_DATE
                );

        assertThat(count).isZero();
    }

    @Test
    @DisplayName("직원 상태와 입사일 조건을 모두 만족하는 직원만 집계한다")
    void countEmployeesWithMixedConditions() {

        // given
        saveEmployee(
                "김재직",
                "active1@test.com",
                TARGET_DATE.minusYears(1),
                EmployeeStatus.ACTIVE
        );

        saveEmployee(
                "이재직",
                "active2@test.com",
                TARGET_DATE,
                EmployeeStatus.ACTIVE
        );

        saveEmployee(
                "박휴직",
                "leave@test.com",
                TARGET_DATE.minusMonths(3),
                EmployeeStatus.ON_LEAVE
        );

        saveEmployee(
                "최퇴사",
                "resigned@test.com",
                TARGET_DATE.minusMonths(6),
                EmployeeStatus.RESIGNED
        );

        saveEmployee(
                "정예정",
                "future@test.com",
                TARGET_DATE.plusDays(1),
                EmployeeStatus.ACTIVE
        );

        flushAndClear();

        long count = employeeRepository
                .countEmployeesByStatusesAndHireDate(
                        COUNTABLE_STATUSES,
                        TARGET_DATE
                );

        assertThat(count).isEqualTo(3L);
    }

    @Test
    @DisplayName("재직 상태만 전달하면 재직자만 집계한다")
    void countEmployeesWithActiveStatusOnly() {

        saveEmployee(
                "김재직",
                "active@test.com",
                TARGET_DATE.minusMonths(1),
                EmployeeStatus.ACTIVE
        );

        saveEmployee(
                "이휴직",
                "leave@test.com",
                TARGET_DATE.minusMonths(1),
                EmployeeStatus.ON_LEAVE
        );

        flushAndClear();

        long count = employeeRepository
                .countEmployeesByStatusesAndHireDate(
                        List.of(EmployeeStatus.ACTIVE),
                        TARGET_DATE
                );

        assertThat(count).isEqualTo(1L);
    }

    private Employee saveEmployee(
            String name,
            String email,
            LocalDate hireDate,
            EmployeeStatus status
    ) {
        Employee employee = new Employee(
                name,
                email,
                department,
                "백엔드 개발자",
                hireDate,
                null
        );

        employee.update(
                null,
                null,
                null,
                null,
                null,
                status
        );

        return employeeRepository.save(employee);
    }

    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }
}