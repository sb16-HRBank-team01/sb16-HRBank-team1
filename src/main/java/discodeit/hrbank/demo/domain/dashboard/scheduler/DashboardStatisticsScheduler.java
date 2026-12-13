package discodeit.hrbank.demo.domain.dashboard.scheduler;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.ZoneId;

import discodeit.hrbank.demo.domain.dashboard.service.DashboardStatisticsService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
@RequiredArgsConstructor
public class DashboardStatisticsScheduler {

    private static final ZoneId ZONE_ID = ZoneId.of("Asia/Seoul");

    private final DashboardStatisticsService dashboardStatisticsService;

    // 매시간 정각에 당일 통계 갱신
    @Scheduled(cron = "0 0 * * * *", zone = "Asia/Seoul")
    public void refreshDailyStatistics() {

        LocalDate today = LocalDate.now(ZONE_ID);

        log.info("대시보드 통계 갱신 시작: {}", today);

        dashboardStatisticsService.refreshStatistics(today);

        log.info("대시보드 통계 갱신 완료: {}", today);
    }

    // 매일 자정에 전날 최종 통계 갱신
    @Scheduled(cron = "0 0 0 * * *", zone = "Asia/Seoul")
    public void refreshYesterdayStatistics() {

        LocalDate yesterday = LocalDate.now(ZONE_ID).minusDays(1);

        log.info("전날 대시보드 통계 갱신 시작: {}", yesterday);

        dashboardStatisticsService.refreshStatistics(yesterday);

        log.info("전날 대시보드 통계 갱신 완료: {}", yesterday);
    }
}
