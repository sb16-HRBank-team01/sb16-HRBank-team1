package discodeit.hrbank.demo.domain.dashboard.service;

import discodeit.hrbank.demo.domain.dashboard.repository.DashboardStatisticsRepository;
import discodeit.hrbank.demo.domain.employee.entity.EmployeeStatus;
import discodeit.hrbank.demo.domain.employee.event.EmployeeHireDateChanged;
import discodeit.hrbank.demo.domain.history.repository.EmployeeChangeHistoryRepository;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class HireDateStatisticsListener {
    private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");

    private final DashboardStatisticsRepository statistics;
    private final EmployeeChangeHistoryRepository histories;

    // 직원 저장 트랜잭션 안에서 변경 구간만 증감한다. 오늘은 대시보드에서 실시간 집계한다.
    @EventListener
    public void onHireDateChanged(EmployeeHireDateChanged event) {
        LocalDate today = LocalDate.now(SEOUL);
        LocalDate before = event.previousHireDate() == null ? today : event.previousHireDate();
        LocalDate after = event.hireDate() == null ? today : event.hireDate();
        boolean earlier = after.isBefore(before);
        LocalDate start = earlier ? after : before;
        LocalDate end = earlier ? before : after;
        if (end.isAfter(today)) {
            end = today;
        }
        if (!start.isBefore(end)) {
            return;
        }

        long delta = earlier ? 1 : -1;
        EmployeeStatus status = event.status();
        if (event.previousHireDate() != null) {
            // 상태 변경일 당일은 변경 후 상태로 집계하고, 그 이전 구간만 이전 상태로 되돌린다.
            for (var change : histories.findStatusChanges(event.employeeNumber(),
                    start.atStartOfDay(SEOUL).toInstant())) {
                LocalDate date = change.getChangedAt().atZone(SEOUL).toLocalDate();
                if (date.isBefore(end)) {
                    adjust(date, end, delta, status);
                    end = date;
                }
                status = EmployeeStatus.valueOf(change.getBeforeStatus());
            }
        }
        if (start.isBefore(end)) {
            adjust(start, end, delta, status);
        }
    }

    private void adjust(LocalDate start, LocalDate end, long delta, EmployeeStatus status) {
        statistics.adjustEmployeeCounts(start, end, delta,
                status == EmployeeStatus.ACTIVE ? delta : 0,
                status == EmployeeStatus.RESIGNED ? delta : 0, Instant.now());
    }
}
