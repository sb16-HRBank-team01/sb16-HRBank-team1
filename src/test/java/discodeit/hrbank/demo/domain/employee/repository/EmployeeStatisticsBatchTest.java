package discodeit.hrbank.demo.domain.employee.repository;

import discodeit.hrbank.demo.domain.dashboard.dto.EmployeeStatistics;
import discodeit.hrbank.demo.domain.dashboard.service.EmployeeHistoricalService;
import discodeit.hrbank.demo.domain.employee.repository.projection.EmployeeStatisticsProjection;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:employee-trend-test;MODE=PostgreSQL",
        "spring.sql.init.mode=never", "spring.jpa.hibernate.ddl-auto=create-drop"})
@Transactional
class EmployeeStatisticsBatchTest {

    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private EmployeeRepository employees;
    @Autowired
    private EmployeeHistoricalService history;

    private void insertEmployees(int size) {
        jdbc.update("""
                INSERT INTO departments (id, name, established_date, created_at, updated_at)
                VALUES (5000, 'Batch', DATE '2020-01-01', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
                """);
        // 사원번호의 문자열 정렬 순서가 숫자 ID 순서와 다르도록 구성한다.
        jdbc.update("""
                INSERT INTO employees (employee_number, name, email, department_id, position,
                    hire_date, status, created_at, updated_at)
                SELECT 'E' || x, 'Name' || x, x || '@example.test', 5000, 'Developer',
                    DATE '2024-01-01',
                    CASE MOD(x, 3) WHEN 0 THEN 'RESIGNED' WHEN 1 THEN 'ACTIVE' ELSE 'ON_LEAVE' END,
                    TIMESTAMP WITH TIME ZONE '2024-01-01 00:00:00+09:00', CURRENT_TIMESTAMP
                FROM SYSTEM_RANGE(1, ?)
                """, size);
    }

    @ParameterizedTest(name = "직원 {0}명 조회 시 사원번호 순서와 배치 경계 검증")
    @ValueSource(ints = {0, 499, 500, 501, 1000, 1001})
    void readsEveryEmployeeExactlyOnce(int size) {
        insertEmployees(size);
        List<String> expected = IntStream.rangeClosed(1, size)
                .mapToObj(i -> "E" + i)
                .sorted()
                .toList();
        PageRequest page = PageRequest.of(0, 500);
        String cursor = null;
        for (int offset = 0; offset < size; offset += page.getPageSize()) {
            var batch = employees.findStatisticsBatch(cursor, page);
            assertThat(batch).extracting(EmployeeStatisticsProjection::employeeNumber)
                    .containsExactlyElementsOf(
                            expected.subList(offset, Math.min(offset + 500, size)));
            cursor = batch.get(batch.size() - 1).employeeNumber();
        }
        assertThat(employees.findStatisticsBatch(cursor, page)).isEmpty();

        LocalDate date = LocalDate.of(2025, 1, 31);
        assertThat(history.aggregateStatisticsAtDates(List.of(date))).containsEntry(date,
                new EmployeeStatistics(size, (size + 2) / 3, size / 3));
    }

    @Test
    void excludesDeletedEmployeesAndReplaysUpdatesAcrossPageBoundary() {
        insertEmployees(1000);
        var numbers = IntStream.rangeClosed(1, 1000).mapToObj(i -> "E" + i).sorted().toList();
        String last = numbers.get(499);
        String first = numbers.get(500);
        jdbc.update("UPDATE employees SET status = 'ACTIVE'");
        jdbc.update("UPDATE employees SET status = 'RESIGNED' WHERE employee_number IN (?, ?)",
                last, first);

        // 두 배치 사이와 전체 범위 양 끝에 현재 직원 테이블에 없는 사번을 넣는다.
        for (String number : List.of("A", last + "-", "Z")) {
            insertHistory(number, "DELETED");
        }
        insertHistory(last, "UPDATED");
        insertHistory(first, "UPDATED");
        jdbc.update("""
                INSERT INTO diff_log (ch_id, property_name, before_value)
                SELECT id, 'status', 'ACTIVE' FROM employee_change_histories
                """);
        jdbc.update("""
                INSERT INTO diff_log (ch_id, property_name, before_value)
                SELECT id, 'hireDate', '2024-01-01' FROM employee_change_histories WHERE type = 'DELETED'
                """);

        LocalDate before = LocalDate.of(2025, 1, 31);
        LocalDate after = before.plusDays(1);
        assertThat(history.aggregateStatisticsAtDates(List.of(before, after, before))).hasSize(2)
                .containsEntry(before, new EmployeeStatistics(1000, 1000, 0))
                .containsEntry(after, new EmployeeStatistics(1000, 998, 2));
        assertThat(history.countEmployeesAt(before)).isEqualTo(1000);
        assertThat(history.countEmployeesAt(after)).isEqualTo(998);
    }

    private void insertHistory(String number, String type) {
        jdbc.update("""
                INSERT INTO employee_change_histories
                    (employee_number, employee_name, type, created_at, ip_address)
                VALUES (?, 'Batch', ?, TIMESTAMP WITH TIME ZONE '2025-02-01 00:00:00+09:00', '127.0.0.1')
                """, number, type);
    }
}
