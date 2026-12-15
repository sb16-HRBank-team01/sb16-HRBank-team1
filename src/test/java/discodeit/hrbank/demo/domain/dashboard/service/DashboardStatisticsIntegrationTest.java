package discodeit.hrbank.demo.domain.dashboard.service;

import discodeit.hrbank.demo.domain.dashboard.dto.EmployeeTrendDto;
import discodeit.hrbank.demo.domain.dashboard.entity.DashboardStatistics;
import discodeit.hrbank.demo.domain.dashboard.repository.DashboardStatisticsRepository;
import discodeit.hrbank.demo.domain.department.entity.Department;
import discodeit.hrbank.demo.domain.employee.dto.EmployeeCreateRequestDto;
import discodeit.hrbank.demo.domain.employee.dto.EmployeeUpdateRequestDto;
import discodeit.hrbank.demo.domain.employee.entity.Employee;
import discodeit.hrbank.demo.domain.employee.entity.EmployeeStatus;
import discodeit.hrbank.demo.domain.employee.service.EmployeeService;
import discodeit.hrbank.demo.domain.history.entity.ChangeType;
import discodeit.hrbank.demo.domain.history.mapper.HistoryMapper;
import discodeit.hrbank.demo.domain.history.service.EmployeeSnapshot;
import discodeit.hrbank.demo.domain.history.service.HistoryService;
import jakarta.persistence.EntityManager;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.transaction.TestTransaction;
import org.springframework.transaction.annotation.Transactional;
import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:dashboard-trend-test;MODE=PostgreSQL",
        "spring.sql.init.mode=never", "spring.jpa.hibernate.ddl-auto=create-drop"})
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
    @Autowired
    private EmployeeService employees;

    @Test
    void scheduledRefreshWaitsForEmployeeRollback() throws Exception {
        createEmployee(today);
        assertStored(1, 1, 0);
        var refresh = CompletableFuture.supplyAsync(() -> statistics.refreshStatistics(today));
        try {
            org.junit.jupiter.api.Assertions.assertThrows(TimeoutException.class,
                    () -> refresh.get(150, TimeUnit.MILLISECONDS));
        } finally {
            TestTransaction.flagForRollback();
            TestTransaction.end();
        }
        assertThat(refresh.get(5, TimeUnit.SECONDS).getTotalEmployees()).isZero();
    }

    @Test
    void deletedEmployeeDoesNotOffsetBackdatedHireEvenAfterRebuildingStatistics() {
        LocalDate first = today.minusDays(5);
        LocalDate target = today.minusDays(2);
        long id = createEmployee(first);
        moveHistoryTo(ChangeType.CREATED, first);
        correctHireDate(id, first, EmployeeStatus.RESIGNED);
        moveHistoryTo(ChangeType.UPDATED, target);
        statistics.initializeStatistics(first, today);
        flushAndClear();
        assertThat(countOn(target.minusDays(1))).isOne();
        assertThat(countOn(target)).isZero();

        employees.delete(id, "test", "127.0.0.1");
        flushAndClear();
        assertThat(countOn(target.minusDays(1))).isZero();
        assertThat(repository.findByStatisticsDate(target).orElseThrow().getResignedEmployees())
                .isZero();
        Department department = em.createQuery("select d from Department d", Department.class)
                .getSingleResult();
        var request = new EmployeeCreateRequestDto("Test", "new@example.com", department.getId(),
                "Developer", target.plusDays(1), null);
        long replacement = employees.create(request, null, "127.0.0.1").id();
        correctHireDate(replacement, target, null);
        var expected = new EmployeeTrendDto(target, 1, 1, 0.0);
        assertThat(dashboard.getEmployeeTrend(target, target, "day")).containsExactly(expected);
        statistics.initializeStatistics(first, today);
        flushAndClear();
        assertThat(dashboard.getEmployeeTrend(target, target, "day")).containsExactly(expected);
    }

    @Test
    void currentRowTracksChangesBeforeSchedulerRuns() {
        repository.findByStatisticsDate(today).ifPresent(repository::delete);
        flushAndClear();
        long id = createEmployee(today.minusDays(1));
        assertStored(1, 1, 0);
        for (String unit : new String[]{"day", "week", "month", "quarter", "year"}) {
            var trend = dashboard.getEmployeeTrend(today.minusDays(1), today, unit);
            assertThat(trend.get(trend.size() - 1).count()).as(unit).isOne();
        }
        correctHireDate(id, today, null);
        assertThat(countOn(today.minusDays(1))).isZero();
        assertStored(1, 1, 0);
        correctHireDate(id, today, EmployeeStatus.ON_LEAVE);
        assertStored(1, 0, 0);
        correctHireDate(id, today, EmployeeStatus.RESIGNED);
        assertStored(1, 0, 1);
        statistics.refreshStatistics(today);
        assertStored(1, 0, 1);
        correctHireDate(id, today.plusDays(1), EmployeeStatus.ACTIVE);
        assertStored(0, 0, 0);
        correctHireDate(id, today, null);
        assertStored(1, 1, 0);
        employees.delete(id, "test", "127.0.0.1");
        assertStored(0, 0, 0);
    }

    private void assertStored(long total, long active, long resigned) {
        flushAndClear();
        var row = repository.findByStatisticsDate(today).orElseThrow();
        assertThat(row.getTotalEmployees()).isEqualTo(total);
        assertThat(row.getActiveEmployees()).isEqualTo(active);
        assertThat(row.getResignedEmployees()).isEqualTo(resigned);
    }

    @Test
    void backdatedHireChangesStoredMonthEndsAndSurvivesRestart() {
        LocalDate month = today.withDayOfMonth(1).minusMonths(3);
        long id = createEmployee(month);
        assertThat(dashboard.getEmployeeTrend(month, today, "month")).extracting(
                EmployeeTrendDto::count).containsExactly(1L, 1L, 1L, 1L);
        assertThat(countOn(month.minusDays(1))).isZero();
        assertThat(countOn(month)).isOne();

        correctHireDate(id, month.plusMonths(2), null);
        assertThat(dashboard.getEmployeeTrend(month, today, "month")).extracting(
                EmployeeTrendDto::count).containsExactly(0L, 0L, 1L, 1L);
        correctHireDate(id, month.plusMonths(1), EmployeeStatus.RESIGNED);
        var trend = dashboard.getEmployeeTrend(month, today, "month");
        assertThat(trend).extracting(EmployeeTrendDto::count).containsExactly(0L, 1L, 1L, 0L);
        assertThat(repository.findByStatisticsDate(month.plusMonths(1))
                .orElseThrow()
                .getActiveEmployees()).isEqualTo(1L);

        statistics.initializeStatistics(month.minusDays(1), today);
        flushAndClear();
        assertThat(dashboard.getEmployeeTrend(month, today, "month")).isEqualTo(trend);
    }

    @Test
    void correctingHireDateAcrossResignationAdjustsBothStatusPeriods() {
        LocalDate first = today.minusDays(5);
        LocalDate resignation = today.minusDays(3);
        long id = createEmployee(first);
        moveHistoryTo(ChangeType.CREATED, first);
        changeStatus(em.find(Employee.class, id), EmployeeStatus.RESIGNED);
        moveHistoryTo(ChangeType.UPDATED, resignation);
        statistics.initializeStatistics(first, today);
        flushAndClear();

        correctHireDate(id, today, null);
        assertThat(countOn(first)).isZero();
        assertThat(repository.findByStatisticsDate(resignation)
                .orElseThrow()
                .getResignedEmployees()).isZero();

        correctHireDate(id, first, null);
        assertThat(countOn(first)).isOne();
        assertThat(countOn(resignation.minusDays(1))).isOne();
        assertThat(countOn(resignation)).isZero();
        assertThat(repository.findByStatisticsDate(resignation)
                .orElseThrow()
                .getResignedEmployees()).isEqualTo(1L);
    }

    private void moveHistoryTo(ChangeType type, LocalDate date) {
        em.flush();
        em.createQuery(
                        "update EmployeeChangeHistory h set h.createdAt = :time where h.type = :type")
                .setParameter("time", date.atStartOfDay(SEOUL).toInstant())
                .setParameter("type", type)
                .executeUpdate();
        em.clear();
    }

    @Test
    void futureHireAndCorrectionsAcrossTodayRespectInclusiveStart() {
        LocalDate yesterday = today.minusDays(1);
        long id = createEmployee(today.plusDays(2));
        assertThat(countOn(today)).isZero();
        assertThat(countOn(yesterday)).isZero();
        correctHireDate(id, yesterday, EmployeeStatus.ON_LEAVE);
        assertThat(countOn(today)).isOne();
        assertThat(countOn(yesterday)).isOne();
        correctHireDate(id, today.plusDays(1), null);
        assertThat(countOn(today)).isZero();
        assertThat(countOn(yesterday)).isZero();
    }

    private long createEmployee(LocalDate hireDate) {
        Department department = new Department("개발팀", "개발", today.minusYears(2));
        em.persist(department);
        var request = new EmployeeCreateRequestDto("김직원", "employee@test.com", department.getId(),
                "개발자", hireDate, null);
        long id = employees.create(request, null, "127.0.0.1").id();
        flushAndClear();
        return id;
    }

    private void correctHireDate(long id, LocalDate date, EmployeeStatus status) {
        employees.update(id,
                new EmployeeUpdateRequestDto(null, null, null, null, date, status, null), null,
                "127.0.0.1");
        flushAndClear();
    }

    private long countOn(LocalDate date) {
        return dashboard.getEmployeeTrend(date, date, "day").get(0).count();
    }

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
        assertThat(repository.findByStatisticsDate(yesterday)
                .orElseThrow()
                .getActiveEmployees()).isEqualTo(1L);
        assertThat(todayTrend()).isEqualTo(new EmployeeTrendDto(today, 0, -1, -100.0));
        assertThat(statistics.initializeStatistics(last, today)).isZero();
        flushAndClear();
        assertThat(repository.findByStatisticsDateBetweenOrderByStatisticsDateAsc(last,
                today)).hasSize(3);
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
        Employee employee = new Employee("김직원", "employee@test.com", department, "개발자", hireDate,
                null);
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
