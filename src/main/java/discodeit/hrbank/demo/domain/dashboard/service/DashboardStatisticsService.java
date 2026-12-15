package discodeit.hrbank.demo.domain.dashboard.service;

import discodeit.hrbank.demo.domain.dashboard.dto.EmployeeStatistics;
import discodeit.hrbank.demo.domain.dashboard.entity.DashboardStatistics;
import discodeit.hrbank.demo.domain.dashboard.repository.DashboardStatisticsRepository;
import discodeit.hrbank.demo.domain.department.repository.DepartmentRepository;
import discodeit.hrbank.demo.domain.employee.event.EmployeeStatisticsChanged;
import discodeit.hrbank.demo.global.exception.BusinessLogicException;
import discodeit.hrbank.demo.global.exception.ExceptionCode;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class DashboardStatisticsService {

    private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");

    private final DashboardStatisticsRepository dashboardStatisticsRepository;
    private final EmployeeHistoricalService employeeHistoricalService;
    private final DepartmentRepository departmentRepository;

    @EventListener
    @Transactional
    public void onEmployeeStatisticsChanged(EmployeeStatisticsChanged event) {
        refreshToday(LocalDate.now(SEOUL));
    }

    // Serialize employee changes and scheduled refreshes before reading current counts.
    private DashboardStatistics refreshToday(LocalDate today) {
        DashboardStatistics row = dashboardStatisticsRepository.findForUpdate(today)
                .orElseGet(() -> {
                    dashboardStatisticsRepository.ensureDailyRow(today);
                    return dashboardStatisticsRepository.findForUpdate(today).orElseThrow();
                });
        EmployeeStatistics counts = dashboardStatisticsRepository.aggregateCurrentEmployees(today);
        row.updateStatistics(counts.totalEmployees(), counts.activeEmployees(),
                counts.resignedEmployees(), departmentRepository.count());
        return row;
    }

    @Transactional
    public DashboardStatistics refreshStatistics(LocalDate statisticsDate) {
        if (LocalDate.now(SEOUL).equals(statisticsDate)) {
            return refreshToday(statisticsDate);
        }

        Optional<DashboardStatistics> existingStatistics = dashboardStatisticsRepository.findForUpdate(
                statisticsDate);
        EmployeeStatistics employeeStatistics = employeeHistoricalService.aggregateStatisticsBetween(
                statisticsDate, statisticsDate).get(statisticsDate);
        Long totalDepartments = existingStatistics.map(DashboardStatistics::getTotalDepartments)
                .orElse(null);

        if (existingStatistics.isPresent()) {

            DashboardStatistics statistics = existingStatistics.get();

            statistics.updateStatistics(employeeStatistics.totalEmployees(),
                    employeeStatistics.activeEmployees(), employeeStatistics.resignedEmployees(),
                    totalDepartments);

            return statistics;
        }

        DashboardStatistics statistics = new DashboardStatistics(
                employeeStatistics.totalEmployees(), employeeStatistics.activeEmployees(),
                employeeStatistics.resignedEmployees(), totalDepartments, statisticsDate);

        return dashboardStatisticsRepository.save(statistics);
    }

    @Transactional(isolation = Isolation.REPEATABLE_READ)
    public int initializeStatistics(LocalDate startDate, LocalDate today) {
        if (startDate == null || today == null || !today.equals(LocalDate.now(SEOUL))) {
            throw new BusinessLogicException(ExceptionCode.INVALID_STATISTICS_DATE);
        }

        if (startDate.isAfter(today)) {
            throw new BusinessLogicException(ExceptionCode.INVALID_DATE_RANGE);
        }

        List<DashboardStatistics> existingStatistics = dashboardStatisticsRepository.findByStatisticsDateBetweenOrderByStatisticsDateAsc(
                startDate, today);

        Map<LocalDate, DashboardStatistics> statisticsMap = existingStatistics.stream()
                .collect(Collectors.toMap(DashboardStatistics::getStatisticsDate,
                        statistics -> statistics));

        // 초기화 범위보다 오래된 행도 삭제된 직원이 남지 않도록 재집계한다.
        List<LocalDate> targetDates = new ArrayList<>();
        for (DashboardStatistics row : dashboardStatisticsRepository
                .findByStatisticsDateBeforeOrderByStatisticsDateAsc(startDate)) {
            statisticsMap.put(row.getStatisticsDate(), row);
            targetDates.add(row.getStatisticsDate());
        }
        startDate.datesUntil(today.plusDays(1)).forEach(targetDates::add);
        int missingDays = 0;

        Map<LocalDate, EmployeeStatistics> aggregatedStatistics = employeeHistoricalService.aggregateStatisticsAtDates(
                targetDates);

        long totalDepartments = departmentRepository.count();

        List<DashboardStatistics> newStatistics = new ArrayList<>();

        for (LocalDate date : targetDates) {

            EmployeeStatistics statistics = aggregatedStatistics.get(date);

            DashboardStatistics existing = statisticsMap.get(date);

            Long departmentCount = date.equals(today) ? Long.valueOf(totalDepartments) : null;

            if (existing != null) {

                if (!date.equals(today)) {
                    departmentCount = existing.getTotalDepartments();
                }

                existing.updateStatistics(statistics.totalEmployees(), statistics.activeEmployees(),
                        statistics.resignedEmployees(), departmentCount);

            } else {

                if (date.isBefore(today)) {
                    missingDays++;
                }
                newStatistics.add(new DashboardStatistics(statistics.totalEmployees(),
                        statistics.activeEmployees(), statistics.resignedEmployees(),
                        departmentCount, date));
            }
        }

        if (!newStatistics.isEmpty()) {
            dashboardStatisticsRepository.saveAll(newStatistics);
        }

        return missingDays;
    }
}
