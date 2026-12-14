package discodeit.hrbank.demo.domain.dashboard.service;

import com.sun.management.ThreadMXBean;
import discodeit.hrbank.demo.domain.dashboard.dto.EmployeeStatistics;
import java.lang.management.ManagementFactory;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.LongAccumulator;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * HRBANK_BENCHMARK=true로 설정하고 이 클래스만 --rerun-tasks로 실행한다.
 * PostgreSQL은 빈 로컬 전용 DB history_benchmark에 schema.sql을 먼저 적용하고
 * HRBANK_BENCHMARK_PG_PORT, HRBANK_BENCHMARK_PG_PASSWORD를 설정한다.
 * 할당량은 호출 스레드에서 측정한 누적 바이트이며 최대 힙 사용량과 다르다.
 */
@EnabledIfEnvironmentVariable(named = "HRBANK_BENCHMARK", matches = "true")
@SpringBootTest(properties = {"spring.datasource.url=jdbc:h2:mem:history-benchmark;MODE=PostgreSQL",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.hibernate.ddl-auto=create-drop", "spring.jpa.show-sql=false",
        "spring.sql.init.mode=never", "scheduler.backup.rate=3600000"})
@DirtiesContext
class EmployeeHistoricalPerformanceTest {

    private static final List<LocalDate> MONTH_ENDS = IntStream.rangeClosed(1, 12)
            .mapToObj(month -> LocalDate.of(2025, month, 1).plusMonths(1).minusDays(1))
            .toList();
    private static final int RUNS = 5;
    private static final String PG_PORT = System.getenv("HRBANK_BENCHMARK_PG_PORT");
    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private EmployeeHistoricalService service;

    @DynamicPropertySource
    static void localPostgres(DynamicPropertyRegistry properties) {
        if (PG_PORT == null) {
            return;
        }
        int port = Integer.parseInt(PG_PORT);
        properties.add("spring.datasource.url",
                () -> "jdbc:postgresql://127.0.0.1:" + port + "/history_benchmark");
        properties.add("spring.datasource.driver-class-name", () -> "org.postgresql.Driver");
        properties.add("spring.datasource.username", () -> "benchmark");
        properties.add("spring.datasource.password",
                () -> System.getenv("HRBANK_BENCHMARK_PG_PASSWORD"));
        properties.add("spring.jpa.hibernate.ddl-auto", () -> "none");
    }

    @Test
    void restoreTwelveMonthEnds() {
        ThreadMXBean threads = ManagementFactory.getPlatformMXBean(ThreadMXBean.class);
        assertThat(threads).isNotNull();
        assertThat(threads.isThreadAllocatedMemoryEnabled()).isTrue();

        jdbc.update("""
                INSERT INTO departments (id, name, established_date, created_at, updated_at)
                VALUES (1, 'Benchmark', DATE '2020-01-01', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
                """);
        int previous = 0;
        for (int size : List.of(10_000, 30_000)) {
            insertEmployeesAndHistory(previous + 1, size);
            previous = size;
            for (int i = 0; i < 2; i++) {
                verifyCounts(service.aggregateStatisticsAtDates(MONTH_ENDS), size);
            }

            double[] elapsed = new double[RUNS];
            double[] allocated = new double[RUNS];
            for (int i = 0; i < RUNS; i++) {
                long before = threads.getCurrentThreadAllocatedBytes();
                long start = System.nanoTime();
                var result = service.aggregateStatisticsAtDates(MONTH_ENDS);
                elapsed[i] = (System.nanoTime() - start) / 1_000_000.0;
                allocated[i] = (threads.getCurrentThreadAllocatedBytes() - before) / 1_048_576.0;
                verifyCounts(result, size);
            }
            Arrays.sort(elapsed);
            Arrays.sort(allocated);
            System.out.printf(Locale.ROOT,
                    "BENCHMARK db=%s employees=%d runs=%d medianMs=%.1f rangeMs=%.1f..%.1f " +
                            "medianAllocatedMiB=%.1f maxHeapMiB=%d%n",
                    PG_PORT == null ? "H2" : "PostgreSQL", size, RUNS, elapsed[RUNS / 2],
                    elapsed[0], elapsed[RUNS - 1], allocated[RUNS / 2],
                    Runtime.getRuntime().maxMemory() / 1_048_576);
            measureHeap(size);
        }
    }

    // 시간 측정과 분리한다. JVM 전체 힙의 관측값이며 GC 시점과 H2 데이터도 영향을 준다.
    private void measureHeap(int size) {
        var memory = ManagementFactory.getMemoryMXBean();
        var peak = new LongAccumulator(Long::max, 0);
        var sampler = Executors.newSingleThreadScheduledExecutor();
        try {
            System.gc();
            long baseline = memory.getHeapMemoryUsage().getUsed();
            peak.accumulate(baseline);
            var sampling = sampler.scheduleAtFixedRate(
                    () -> peak.accumulate(memory.getHeapMemoryUsage().getUsed()), 0, 2,
                    TimeUnit.MILLISECONDS);
            var result = service.aggregateStatisticsAtDates(MONTH_ENDS);
            sampling.cancel(false);
            peak.accumulate(memory.getHeapMemoryUsage().getUsed());
            verifyCounts(result, size);
            System.out.printf(Locale.ROOT,
                    "BENCHMARK db=%s employees=%d baselineMiB=%.1f sampledPeakMiB=%.1f deltaMiB=%.1f%n",
                    PG_PORT == null ? "H2" : "PostgreSQL", size, baseline / 1_048_576.0,
                    peak.get() / 1_048_576.0, (peak.get() - baseline) / 1_048_576.0);
        } finally {
            sampler.shutdownNow();
        }
    }

    private void verifyCounts(Map<LocalDate, EmployeeStatistics> result, int size) {
        assertThat(result).hasSize(12);
        for (LocalDate date : MONTH_ENDS) {
            int resigned = date.getMonthValue() < 7 ? 0 : size / 5;
            int onLeave = date.getMonthValue() < 7 ? 0 : size / 5;
            assertThat(result.get(date)).as("통계 기준일 %s", date)
                    .isEqualTo(new EmployeeStatistics(size, size - resigned - onLeave, resigned));
        }
    }

    // 7월 1일에 20% 퇴사, 20% 휴직, 나머지는 직함만 변경한다.
    private void insertEmployeesAndHistory(int first, int last) {
        jdbc.update("""
                        INSERT INTO employees (id, employee_number, name, email, department_id,
                            position, hire_date, status, created_at, updated_at)
                        SELECT x, 'E' || x, 'Name' || x, x || '@example.test', 1, 'Senior',
                            DATE '2024-01-01',
                            CASE MOD(x, 5) WHEN 0 THEN 'RESIGNED' WHEN 1 THEN 'ON_LEAVE' ELSE 'ACTIVE' END,
                            TIMESTAMP WITH TIME ZONE '2024-01-01 00:00:00+09:00',
                            TIMESTAMP WITH TIME ZONE '2025-07-01 00:00:00+09:00'
                        FROM %s
                        """.formatted(
                        PG_PORT == null ? "SYSTEM_RANGE(?, ?)" : "generate_series(?, ?) AS s(x)"), first,
                last);
        jdbc.update("""
                INSERT INTO employee_change_histories
                    (id, type, employee_number, employee_name, ip_address, created_at)
                SELECT id, 'UPDATED', employee_number, name, '127.0.0.1', updated_at
                FROM employees WHERE id BETWEEN ? AND ?
                """, first, last);
        jdbc.update("""
                INSERT INTO diff_log (ch_id, property_name, before_value, after_value)
                SELECT id, 'position', 'Junior', position
                FROM employees WHERE id BETWEEN ? AND ?
                """, first, last);
        jdbc.update("""
                INSERT INTO diff_log (ch_id, property_name, before_value, after_value)
                SELECT id, 'status', 'ACTIVE', status
                FROM employees WHERE id BETWEEN ? AND ? AND status <> 'ACTIVE'
                """, first, last);
    }
}
