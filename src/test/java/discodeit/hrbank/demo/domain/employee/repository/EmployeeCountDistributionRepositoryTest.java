package discodeit.hrbank.demo.domain.employee.repository;

import discodeit.hrbank.demo.domain.department.entity.Department;
import discodeit.hrbank.demo.domain.employee.entity.Employee;
import discodeit.hrbank.demo.domain.employee.entity.EmployeeStatus;
import discodeit.hrbank.demo.domain.employee.repository.projection.EmployeeDistributionProjection;
import jakarta.persistence.EntityManager;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import static discodeit.hrbank.demo.domain.employee.entity.EmployeeStatus.ACTIVE;
import static discodeit.hrbank.demo.domain.employee.entity.EmployeeStatus.ON_LEAVE;
import static discodeit.hrbank.demo.domain.employee.entity.EmployeeStatus.RESIGNED;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:employee-trend-test;MODE=PostgreSQL",
        "spring.sql.init.mode=never", "spring.jpa.hibernate.ddl-auto=create-drop"})
@Transactional
class EmployeeCountDistributionRepositoryTest {

    private static final LocalDate START = LocalDate.of(2024, 2, 1);
    private static final LocalDate END = LocalDate.of(2024, 2, 29);

    @Autowired
    private EntityManager em;
    @Autowired
    private EmployeeRepository employees;

    @BeforeEach
    void setUp() {
        Department a = new Department("A", "개발", START.minusYears(1));
        Department b = new Department("B", "기획", START.minusYears(1));
        em.persist(a);
        em.persist(b);
        add("first", a, "Dev", START, ACTIVE);
        add("last", a, "Lead", END, ACTIVE);
        add("before", b, "Dev", START.minusDays(1), ACTIVE);
        add("leave", b, "Lead", START.plusDays(1), ON_LEAVE);
        add("former", b, "Manager", END, RESIGNED);
        add("after", b, "Manager", END.plusDays(1), ON_LEAVE);
        em.flush();
        em.clear();
    }

    @Test
    void countsAllStatusesUpToAndIncludingEndDate() {
        assertThat(employees.countEmployees(null, null, END)).isEqualTo(5);
        assertThat(employees.countEmployees(null, START, END)).isEqualTo(4);
        assertThat(employees.countEmployees(null, END, END)).isEqualTo(2);
    }

    @ParameterizedTest
    @CsvSource({"ACTIVE, 2", "ON_LEAVE, 1", "RESIGNED, 1"})
    void combinesStatusAndInclusiveHireDates(EmployeeStatus status, long expected) {
        assertThat(employees.countEmployees(status, START, END)).isEqualTo(expected);
    }

    @Test
    void activeCountIncludesEarlierHiresOnlyWhenStartDateIsOmitted() {
        assertThat(employees.countEmployees(ACTIVE, null, END)).isEqualTo(3);
        assertThat(employees.countEmployees(ACTIVE, START, END)).isEqualTo(2);
    }

    @Test
    void returnsZeroWhenNoHireDatesMatch() {
        assertThat(employees.countEmployees(null, null, START.minusDays(2))).isZero();
    }

    @Test
    void groupsActiveEmployeesByDepartmentAndOmitsEmptyGroups() {
        assertThat(employees.countByDepartment(ACTIVE)).extracting(
                        EmployeeDistributionProjection::getGroupKey,
                        EmployeeDistributionProjection::getEmployeeCount)
                .containsExactly(tuple("A", 2L), tuple("B", 1L));
        assertThat(employees.countByDepartment(RESIGNED)).extracting(
                EmployeeDistributionProjection::getGroupKey,
                EmployeeDistributionProjection::getEmployeeCount).containsExactly(tuple("B", 1L));
    }

    @Test
    void groupsPositionsAcrossDepartmentsAndBreaksTiesByName() {
        assertThat(employees.countByPosition(ACTIVE)).extracting(
                        EmployeeDistributionProjection::getGroupKey,
                        EmployeeDistributionProjection::getEmployeeCount)
                .containsExactly(tuple("Dev", 2L), tuple("Lead", 1L));
        assertThat(employees.countByPosition(ON_LEAVE)).extracting(
                        EmployeeDistributionProjection::getGroupKey,
                        EmployeeDistributionProjection::getEmployeeCount)
                .containsExactly(tuple("Lead", 1L), tuple("Manager", 1L));
    }

    private void add(String name, Department department, String position, LocalDate hireDate,
                     EmployeeStatus status) {
        Employee employee = new Employee(name, name + "@example.test", department, position,
                hireDate, null);
        employee.update(null, null, null, null, null, status);
        em.persist(employee);
    }
}
