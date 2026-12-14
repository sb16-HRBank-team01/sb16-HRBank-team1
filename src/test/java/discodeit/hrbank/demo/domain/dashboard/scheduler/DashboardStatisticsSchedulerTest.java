package discodeit.hrbank.demo.domain.dashboard.scheduler;

import discodeit.hrbank.demo.domain.dashboard.service.DashboardStatisticsService;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import org.junit.jupiter.api.Test;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.scheduling.support.CronExpression;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;

class DashboardStatisticsSchedulerTest {

    private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");
    private final DashboardStatisticsService service = mock(DashboardStatisticsService.class);
    private final DashboardStatisticsScheduler scheduler = new DashboardStatisticsScheduler(
            service);

    @Test
    void hourlyJobRefreshesToday() throws NoSuchMethodException {
        assertSchedule("refreshDailyStatistics", 1);
        LocalDate today = LocalDate.now(SEOUL);
        scheduler.refreshDailyStatistics();
        verify(service).refreshStatistics(today);
        verifyNoMoreInteractions(service);
    }

    @Test
    void midnightJobRefreshesYesterday() throws NoSuchMethodException {
        assertSchedule("refreshYesterdayStatistics", 24);
        LocalDate today = LocalDate.now(SEOUL);
        scheduler.refreshYesterdayStatistics();
        verify(service).refreshStatistics(today.minusDays(1));
        verifyNoMoreInteractions(service);
    }

    private void assertSchedule(String method, int intervalHours) throws NoSuchMethodException {
        Scheduled scheduled = DashboardStatisticsScheduler.class.getMethod(method)
                .getAnnotation(Scheduled.class);
        assertThat(scheduled.zone()).isEqualTo(SEOUL.getId());
        CronExpression cron = CronExpression.parse(scheduled.cron());
        ZonedDateTime midnight = LocalDate.of(2026, 1, 1).atStartOfDay(SEOUL);
        assertThat(cron.next(midnight.minusSeconds(1))).isEqualTo(midnight);
        assertThat(cron.next(midnight)).isEqualTo(midnight.plusHours(intervalHours));
    }
}
