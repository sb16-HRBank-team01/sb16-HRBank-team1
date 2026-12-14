package discodeit.hrbank.demo.domain.dashboard.service;

import discodeit.hrbank.demo.domain.dashboard.dto.EmployeeHistoricalState;
import discodeit.hrbank.demo.domain.dashboard.dto.EmployeeStatistics;
import discodeit.hrbank.demo.domain.employee.entity.EmployeeStatus;
import discodeit.hrbank.demo.domain.history.repository.EmployeeChangeHistoryRepository;
import discodeit.hrbank.demo.domain.history.repository.projection.EmployeeHistoryProjection;
import discodeit.hrbank.demo.global.exception.BusinessLogicException;
import discodeit.hrbank.demo.global.exception.ExceptionCode;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:dashboard-trend-test;MODE=PostgreSQL",
        "spring.sql.init.mode=never", "spring.jpa.hibernate.ddl-auto=create-drop"})
@Transactional
class EmployeeHistoricalServiceIntegrationTest {

    private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");
    private static final LocalDate DAY = LocalDate.of(2025, 2, 1);

    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private EmployeeHistoricalService service;
    @Autowired
    private EmployeeChangeHistoryRepository repository;

    @Test
    void restoresMoreThanOneFetchOfDeletedEmployeesWithoutCurrentRows() {
        jdbc.update("""
                INSERT INTO employee_change_histories
                    (type, employee_number, employee_name, ip_address, created_at)
                SELECT 'DELETED', 'D' || x, 'Kim', '127.0.0.1', ?
                FROM SYSTEM_RANGE(1, 501)
                """, DAY.atStartOfDay(SEOUL).toOffsetDateTime());
        jdbc.update("""
                INSERT INTO diff_log (ch_id, property_name, before_value)
                SELECT id, 'hireDate', '2024-01-01' FROM employee_change_histories
                """);
        jdbc.update("""
                INSERT INTO diff_log (ch_id, property_name, before_value)
                SELECT id, 'status', 'ON_LEAVE' FROM employee_change_histories
                """);

        LocalDate previous = DAY.minusDays(1);
        assertThat(service.aggregateStatisticsBetween(previous, DAY)).containsEntry(previous,
                        new EmployeeStatistics(501, 0, 0))
                .containsEntry(DAY, new EmployeeStatistics(0, 0, 0));
        assertThat(service.countEmployeesAt(previous)).isEqualTo(501);
        assertThat(service.restoreEmployeesAt(previous)).hasSize(501);
    }

    @Test
    void countsDeletedEmployeeFromHireDateButPreservesAuditRegistrationDate() {
        event(101, "CREATED", DAY.minusDays(2));
        event(102, "UPDATED", DAY.minusDays(1));
        diff(102, "status", "ACTIVE");
        event(103, "DELETED", DAY);
        diff(103, "hireDate", "2025-01-01");
        diff(103, "status", "ON_LEAVE");

        var counts = service.aggregateStatisticsAtDates(
                List.of(DAY.minusDays(2), DAY, DAY.minusDays(3), DAY.minusDays(1)));

        assertThat(counts).containsEntry(DAY, new EmployeeStatistics(0, 0, 0))
                .containsEntry(DAY.minusDays(1), new EmployeeStatistics(1, 0, 0))
                .containsEntry(DAY.minusDays(2), new EmployeeStatistics(1, 1, 0))
                .containsEntry(DAY.minusDays(3), new EmployeeStatistics(1, 1, 0));
        assertThat(service.restoreEmployeesAt(DAY.minusDays(3))).isEmpty();
        assertThat(service.countEmployeesAt(LocalDate.of(2024, 12, 31))).isZero();
        assertThat(service.countEmployeesAt(LocalDate.of(2025, 1, 1))).isOne();
    }

    @Test
    void replaysTiedEventsByDescendingIdAtSeoulMidnight() {
        event(101, "UPDATED", DAY);
        diff(101, "hireDate", "2024-12-01");
        diff(101, "status", "ACTIVE");
        event(102, "UPDATED", DAY);
        diff(102, "status", "ON_LEAVE");
        event(103, "DELETED", DAY);
        diff(103, "hireDate", "2025-01-01");
        diff(103, "status", "RESIGNED");

        assertThat(service.restoreEmployeesAt(DAY.minusDays(1))).containsExactly(
                new EmployeeHistoricalState("E101", LocalDate.of(2024, 12, 1),
                        EmployeeStatus.ACTIVE));
        assertThat(service.countEmployeesAt(LocalDate.of(2024, 12, 15))).isZero();
    }

    @Test
    void omitsUnrelatedUpdatesAndReturnsOneRowForCombinedChange() {
        event(101, "UPDATED", DAY);
        diff(101, "position", "Junior");
        event(102, "UPDATED", DAY);
        diff(102, "hireDate", "2025-01-01");
        diff(102, "status", "ACTIVE");
        diff(102, "name", "Kim");

        try (var rows = repository.findHistoriesForRestoration(
                DAY.atStartOfDay(SEOUL).toInstant())) {
            assertThat(rows.toList()).extracting(EmployeeHistoryProjection::id)
                    .containsExactly(102L);
        }
    }

    @Test
    void rejectsNullBeforeValueInsteadOfTreatingItAsUnchanged() {
        event(101, "UPDATED", DAY);
        diff(101, "status", null);
        event(102, "DELETED", DAY);
        diff(102, "hireDate", "2025-01-01");
        diff(102, "status", "RESIGNED");

        assertThatThrownBy(
                () -> service.restoreEmployeesAt(DAY.minusDays(1))).isInstanceOfSatisfying(
                BusinessLogicException.class, ex -> assertThat(ex.getExceptionCode()).isEqualTo(
                        ExceptionCode.HISTORICAL_DATA_INCOMPLETE));
    }

    private void event(long id, String type, LocalDate date) {
        jdbc.update("""
                INSERT INTO employee_change_histories
                    (id, type, employee_number, employee_name, ip_address, created_at)
                VALUES (?, ?, 'E101', 'Kim', '127.0.0.1', ?)
                """, id, type, date.atStartOfDay(SEOUL).toOffsetDateTime());
    }

    private void diff(long id, String property, String before) {
        jdbc.update("INSERT INTO diff_log (ch_id, property_name, before_value) VALUES (?, ?, ?)",
                id, property, before);
    }
}
