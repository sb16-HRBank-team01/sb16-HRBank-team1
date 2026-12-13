package discodeit.hrbank.demo.domain.dashboard.service;

import discodeit.hrbank.demo.domain.dashboard.dto.EmployeeStatistics;
import discodeit.hrbank.demo.domain.dashboard.entity.DashboardStatistics;
import discodeit.hrbank.demo.domain.dashboard.repository.DashboardStatisticsRepository;
import discodeit.hrbank.demo.domain.department.repository.DepartmentRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DashboardStatisticsServiceTest {

    @Mock
    private DashboardStatisticsRepository repository;
    @Mock
    private EmployeeHistoricalService history;
    @Mock
    private DepartmentRepository departments;
    @Captor
    private ArgumentCaptor<List<DashboardStatistics>> savedRows;
    @InjectMocks
    private DashboardStatisticsService service;

    private final LocalDate today = LocalDate.now(ZoneId.of("Asia/Seoul"));

    @Test
    void restartRecountsStoredDaysAndInsertsOnlyMissingDays() {
        LocalDate start = today.minusDays(4);
        LocalDate last = today.minusDays(3);
        LocalDate missing = today.minusDays(2);
        LocalDate yesterday = today.minusDays(1);
        DashboardStatistics older = new DashboardStatistics(10L, 9L, 1L, 2L, start);
        DashboardStatistics stale = new DashboardStatistics(10L, 9L, 1L, 3L, last);
        DashboardStatistics current = new DashboardStatistics(0L, 0L, 0L, 0L, today);
        when(repository.findByStatisticsDateBetweenOrderByStatisticsDateAsc(start, today))
                .thenReturn(List.of(older, stale, current));
        when(history.aggregateStatisticsAtDates(argThat(dates ->
                dates.equals(List.of(start, last, missing, yesterday, today)))))
                .thenReturn(Map.of(
                        start, new EmployeeStatistics(11, 10, 1),
                        last, new EmployeeStatistics(11, 8, 2),
                        missing, new EmployeeStatistics(12, 9, 2),
                        yesterday, new EmployeeStatistics(13, 10, 2),
                        today, new EmployeeStatistics(14, 11, 2)
                ));
        when(departments.count()).thenReturn(5L);

        assertThat(service.initializeStatistics(start, today)).isEqualTo(2);

        assertThat(older.getTotalEmployees()).isEqualTo(11L);
        assertThat(older.getTotalDepartments()).isEqualTo(2L);
        assertThat(stale.getTotalEmployees()).isEqualTo(11L);
        assertThat(stale.getTotalDepartments()).isEqualTo(3L);
        assertThat(current.getTotalEmployees()).isEqualTo(14L);
        assertThat(current.getTotalDepartments()).isEqualTo(5L);
        verify(repository).saveAll(savedRows.capture());
        assertThat(savedRows.getValue())
                .extracting(DashboardStatistics::getStatisticsDate,
                        DashboardStatistics::getTotalEmployees,
                        DashboardStatistics::getTotalDepartments)
                .containsExactlyInAnyOrder(
                        tuple(missing, 12L, null),
                        tuple(yesterday, 13L, null)
                );
    }

    @Test
    void refreshUpdatesYesterdayWithoutOverwritingDepartmentCount() {
        LocalDate yesterday = today.minusDays(1);
        DashboardStatistics existing = new DashboardStatistics(5L, 5L, 0L, 2L, yesterday);
        when(repository.findByStatisticsDate(yesterday)).thenReturn(Optional.of(existing));
        when(history.aggregateStatisticsBetween(yesterday, yesterday))
                .thenReturn(Map.of(yesterday, new EmployeeStatistics(6, 3, 1)));

        assertThat(service.refreshStatistics(yesterday)).isSameAs(existing);
        assertThat(existing.getTotalEmployees()).isEqualTo(6L);
        assertThat(existing.getActiveEmployees()).isEqualTo(3L);
        assertThat(existing.getResignedEmployees()).isEqualTo(1L);
        assertThat(existing.getTotalDepartments()).isEqualTo(2L);
        verify(repository, never()).save(any());
        verifyNoInteractions(departments);
    }
}
