package discodeit.hrbank.demo.domain.dashboard.initializer;

import discodeit.hrbank.demo.domain.dashboard.entity.DashboardStatistics;
import discodeit.hrbank.demo.domain.dashboard.repository.DashboardStatisticsRepository;
import discodeit.hrbank.demo.domain.dashboard.service.DashboardStatisticsService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Component
@RequiredArgsConstructor
public class DashboardStatisticsInitializer {

    private static final ZoneId ZONE_ID = ZoneId.of("Asia/Seoul");

    private final DashboardStatisticsRepository dashboardStatisticsRepository;
    private final DashboardStatisticsService dashboardStatisticsService;

    @EventListener(ApplicationReadyEvent.class)
    public void initializeStatistics() {

        LocalDate today = LocalDate.now(ZONE_ID);
        LocalDate startDate = today.minusYears(1);

        log.info("대시보드 통계 초기화 시작");

        Set<LocalDate> existingDates = dashboardStatisticsRepository
                .findByStatisticsDateBetweenOrderByStatisticsDateAsc(
                        startDate, today)
                .stream()
                .map(DashboardStatistics::getStatisticsDate)
                .collect(Collectors.toSet());

        int restoredCount = 0;

        for (LocalDate date = startDate;
             date.isBefore(today);
             date = date.plusDays(1)) {

            if (!existingDates.contains(date)) {
                dashboardStatisticsService.refreshStatistics(date);
                restoredCount++;
            }
        }

        dashboardStatisticsService.refreshStatistics(today);

        log.info("대시보드 통계 초기화 완료: 복구된 날짜 {}개", restoredCount);
    }
}