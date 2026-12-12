package discodeit.hrbank.demo.domain.dashboard.initializer;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.ZoneId;

import discodeit.hrbank.demo.domain.dashboard.service.DashboardStatisticsService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
@RequiredArgsConstructor
public class DashboardStatisticsInitializer implements ApplicationRunner {

    private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");

    private final DashboardStatisticsService dashboardStatisticsService;

    @Override
    public void run(ApplicationArguments args) {

        LocalDate today = LocalDate.now(SEOUL);
        LocalDate startDate = today.minusYears(1);

        log.info("대시보드 통계 초기화 시작");

        int restoredCount = dashboardStatisticsService
                .initializeStatistics(startDate, today);

        log.info(
                "대시보드 통계 초기화 완료 - 복원된 과거 통계: {}건",
                restoredCount
        );
    }
}
