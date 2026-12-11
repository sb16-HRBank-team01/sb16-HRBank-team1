package discodeit.hrbank.demo.domain.dashboard.scheduler;

import discodeit.hrbank.demo.domain.dashboard.service.DashboardStatisticsService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.ZoneId;

@Slf4j
@Component
@RequiredArgsConstructor
public class DashboardStatisticsScheduler {

    private static final ZoneId ZONE_ID = ZoneId.of("Asia/Seoul");

    private final DashboardStatisticsService dashboardStatisticsService;

    @Scheduled(cron = "0 0 * * * *", zone = "Asia/Seoul")
    public void refreshDailyStatistics() {

        LocalDate today = LocalDate.now(ZONE_ID);

        log.info("대시보드 통계 갱신 시작: {}", today);

        dashboardStatisticsService.refreshStatistics(today);

        log.info("대시보드 통계 갱신 완료: {}", today);
    }
}