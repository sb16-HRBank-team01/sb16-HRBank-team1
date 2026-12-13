package discodeit.hrbank.demo.domain.dashboard.service;

import discodeit.hrbank.demo.domain.dashboard.dto.EmployeeTrendDto;
import discodeit.hrbank.demo.domain.dashboard.entity.DashboardStatistics;
import discodeit.hrbank.demo.domain.dashboard.repository.DashboardStatisticsRepository;
import discodeit.hrbank.demo.domain.department.entity.Department;
import discodeit.hrbank.demo.domain.employee.entity.Employee;
import discodeit.hrbank.demo.domain.employee.entity.EmployeeStatus;
import discodeit.hrbank.demo.domain.history.mapper.HistoryMapper;
import discodeit.hrbank.demo.domain.history.service.EmployeeSnapshot;
import discodeit.hrbank.demo.domain.history.service.HistoryService;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:dashboard-trend-test;MODE=PostgreSQL",
        "spring.sql.init.mode=never",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@Transactional
class DashboardStatisticsIntegrationTest {

    private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");
    private final LocalDate today = LocalDate.now(SEOUL);

    @Autowired
    private EntityManager em;
    @Autowired
    private DashboardService dashboard;
    @Autowired
    private DashboardStatisticsService statistics;
    @Autowired
    private DashboardStatisticsRepository repository;
    @Autowired
    private HistoryMapper mapper;
    @Autowired
    private HistoryService history;

    @Test
    void liveTrendReflectsChangesWithoutRefreshingStoredStatistics() {
        statistics.refreshStatistics(today);
        Employee employee = registerEmployee(today);
        assertThat(todayTrend()).isEqualTo(new EmployeeTrendDto(today, 1, 1, 0.0));

        changeStatus(employee, EmployeeStatus.ON_LEAVE);
        assertThat(todayTrend().count()).isEqualTo(1L);

        changeStatus(employee, EmployeeStatus.RESIGNED);
        assertThat(todayTrend().count()).isZero();
    }

    @Test
    void restartRestoresPastDaysBeforeTodaysResignationAndIsIdempotent() {
        LocalDate last = today.minusDays(2);
        LocalDate yesterday = today.minusDays(1);
        Employee employee = registerEmployee(last);
        // 등록 시각을 과거로 옮겨 당시 재직 중이던 직원을 재현한다.
        em.createQuery("update Employee e set e.createdAt = :time where e.id = :id")
                .setParameter("time", last.atStartOfDay(SEOUL).toInstant())
                .setParameter("id", employee.getId())
                .executeUpdate();
        em.clear();
        changeStatus(em.find(Employee.class, employee.getId()), EmployeeStatus.RESIGNED);

        DashboardStatistics stale = repository.findByStatisticsDate(last).orElseThrow();
        stale.updateStatistics(0L, 0L, 0L, 7L);
        repository.delete(repository.findByStatisticsDate(yesterday).orElseThrow());
        flushAndClear();

        assertThat(statistics.initializeStatistics(last, today)).isEqualTo(1);
        flushAndClear();

        DashboardStatistics restored = repository.findByStatisticsDate(last).orElseThrow();
        assertThat(restored.getTotalEmployees()).isEqualTo(1L);
        assertThat(restored.getTotalDepartments()).isEqualTo(7L);
        assertThat(repository.findByStatisticsDate(yesterday).orElseThrow().getActiveEmployees())
                .isEqualTo(1L);
        assertThat(todayTrend()).isEqualTo(new EmployeeTrendDto(today, 0, -1, -100.0));
        assertThat(statistics.initializeStatistics(last, today)).isZero();
        flushAndClear();
        assertThat(repository.findByStatisticsDateBetweenOrderByStatisticsDateAsc(last, today))
                .hasSize(3);
    }

    @Test
    void defaultTrendCoversTwelveMonthsEndingToday() {
        var trend = dashboard.getEmployeeTrend(null, null, null);
        assertThat(trend).hasSize(12);
        for (int i = 0; i < 11; i++) {
            LocalDate monthEnd = today.withDayOfMonth(1).minusMonths(10 - i).minusDays(1);
            assertThat(trend.get(i).date()).isEqualTo(monthEnd);
        }
        assertThat(trend.get(11).date()).isEqualTo(today);
    }

    private Employee registerEmployee(LocalDate hireDate) {
        Department department = new Department("개발팀", "개발", hireDate.minusYears(1));
        em.persist(department);
        Employee employee = new Employee("김직원", "employee@test.com", department,
                "개발자", hireDate, null);
        em.persist(employee);
        return employee;
    }

    private void changeStatus(Employee employee, EmployeeStatus status) {
        EmployeeSnapshot before = mapper.toSnapshot(employee);
        employee.update(null, null, null, null, null, status);
        history.recordUpdated(before, employee, null, "127.0.0.1");
    }

    private EmployeeTrendDto todayTrend() {
        em.flush();
        return dashboard.getEmployeeTrend(today, today, "day").get(0);
    }

    private void flushAndClear() {
        em.flush();
        em.clear();
    }
}
