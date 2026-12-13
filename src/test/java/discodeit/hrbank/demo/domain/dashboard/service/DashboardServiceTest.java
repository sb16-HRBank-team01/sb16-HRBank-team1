package discodeit.hrbank.demo.domain.dashboard.service;

import discodeit.hrbank.demo.domain.dashboard.dto.EmployeeStatistics;
import discodeit.hrbank.demo.domain.dashboard.dto.EmployeeTrendDto;
import discodeit.hrbank.demo.domain.dashboard.entity.DashboardStatistics;
import discodeit.hrbank.demo.domain.dashboard.repository.DashboardStatisticsRepository;
import discodeit.hrbank.demo.domain.employee.entity.EmployeeStatus;
import discodeit.hrbank.demo.domain.employee.repository.EmployeeRepository;
import discodeit.hrbank.demo.global.exception.BusinessLogicException;
import discodeit.hrbank.demo.global.exception.ExceptionCode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DashboardServiceTest {

    @Mock
    private EmployeeRepository employees;
    @Mock
    private DashboardStatisticsRepository statistics;
    @Mock
    private EmployeeHistoricalService history;
    @InjectMocks
    private DashboardService service;

    private final LocalDate today = LocalDate.now(ZoneId.of("Asia/Seoul"));

    @Test
    void usesLiveCountForTodayAndStoredCountForYesterday() {
        LocalDate yesterday = today.minusDays(1);
        when(employees.countEmployeesByStatusesAndHireDate(
                List.of(EmployeeStatus.ACTIVE, EmployeeStatus.ON_LEAVE), today))
                .thenReturn(4L);
        when(statistics.findByStatisticsDateBetweenOrderByStatisticsDateAsc(yesterday, yesterday))
                .thenReturn(List.of(new DashboardStatistics(5L, 2L, 2L, 1L, yesterday)));

        assertThat(service.getEmployeeTrend(today, today, "day"))
                .containsExactly(new EmployeeTrendDto(today, 4, 1, 33.3));
        verifyNoInteractions(history);
    }

    @Test
    void restoresOnlyMissingMonthAndHandlesZeroBaseline() {
        LocalDate january = LocalDate.of(2024, 1, 31);
        LocalDate february = LocalDate.of(2024, 2, 29);
        LocalDate march = LocalDate.of(2024, 3, 31);
        when(statistics.findByStatisticsDateBetweenOrderByStatisticsDateAsc(january, march))
                .thenReturn(List.of(
                        new DashboardStatistics(0L, 0L, 0L, null, january),
                        new DashboardStatistics(2L, 2L, 0L, null, march)
                ));
        when(history.aggregateStatisticsAtDates(List.of(february)))
                .thenReturn(Map.of(february, new EmployeeStatistics(4, 2, 1)));

        assertThat(service.getEmployeeTrend(february.withDayOfMonth(1), march, "month"))
                .containsExactly(
                        new EmployeeTrendDto(february, 3, 3, 0.0),
                        new EmployeeTrendDto(march, 2, -1, -33.3)
                );
        verifyNoInteractions(employees);
    }

    @Test
    void rejectsInvalidTrendRequestsBeforeQuerying() {
        assertInvalid(today, today.minusDays(1), "day", ExceptionCode.INVALID_DATE_RANGE);
        assertInvalid(today, today.plusDays(1), "month", ExceptionCode.INVALID_STATISTICS_DATE);
        assertInvalid(today, today, "hour", ExceptionCode.INVALID_STATISTICS_UNIT);
        verifyNoInteractions(employees, statistics, history);
    }

    private void assertInvalid(LocalDate from, LocalDate to, String unit, ExceptionCode code) {
        assertThatThrownBy(() -> service.getEmployeeTrend(from, to, unit))
                .isInstanceOfSatisfying(BusinessLogicException.class,
                        ex -> assertThat(ex.getExceptionCode()).isEqualTo(code));
    }
}
