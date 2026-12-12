package discodeit.hrbank.demo.domain.dashboard.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import discodeit.hrbank.demo.domain.dashboard.dto.EmployeeStatistics;
import discodeit.hrbank.demo.domain.dashboard.entity.DashboardStatistics;
import discodeit.hrbank.demo.domain.dashboard.repository.DashboardStatisticsRepository;
import discodeit.hrbank.demo.domain.department.repository.DepartmentRepository;
import discodeit.hrbank.demo.global.exception.BusinessLogicException;
import discodeit.hrbank.demo.global.exception.ExceptionCode;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class DashboardStatisticsService {

    private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");

    private final DashboardStatisticsRepository dashboardStatisticsRepository;
    private final EmployeeHistoricalService employeeHistoricalService;
    private final DepartmentRepository departmentRepository;

    @Transactional(isolation = Isolation.REPEATABLE_READ)
    public DashboardStatistics refreshStatistics(LocalDate statisticsDate) {

        EmployeeStatistics employeeStatistics =
                employeeHistoricalService
                        .aggregateStatisticsBetween(statisticsDate, statisticsDate)
                        .get(statisticsDate);

        Optional<DashboardStatistics> existingStatistics =
                dashboardStatisticsRepository
                        .findByStatisticsDate(statisticsDate);

        Long totalDepartments = existingStatistics
                .map(DashboardStatistics::getTotalDepartments)
                .orElse(null);

        if (statisticsDate.equals(LocalDate.now(SEOUL))) {
            totalDepartments = departmentRepository.count();
        }

        if (existingStatistics.isPresent()) {

            DashboardStatistics statistics = existingStatistics.get();

            statistics.updateStatistics(
                    employeeStatistics.totalEmployees(),
                    employeeStatistics.activeEmployees(),
                    employeeStatistics.resignedEmployees(),
                    totalDepartments
            );

            return statistics;
        }

        DashboardStatistics statistics = new DashboardStatistics(
                employeeStatistics.totalEmployees(),
                employeeStatistics.activeEmployees(),
                employeeStatistics.resignedEmployees(),
                totalDepartments,
                statisticsDate
        );

        return dashboardStatisticsRepository.save(statistics);
    }

    @Transactional(isolation = Isolation.REPEATABLE_READ)
    public int initializeStatistics(
            LocalDate startDate,
            LocalDate today
    ) {
        if (startDate == null
                || today == null
                || !today.equals(LocalDate.now(SEOUL))) {
            throw new BusinessLogicException(
                    ExceptionCode.INVALID_STATISTICS_DATE
            );
        }

        if (startDate.isAfter(today)) {
            throw new BusinessLogicException(
                    ExceptionCode.INVALID_DATE_RANGE
            );
        }

        List<DashboardStatistics> existingStatistics =
                dashboardStatisticsRepository
                        .findByStatisticsDateBetweenOrderByStatisticsDateAsc(
                                startDate, today
                        );

        Set<LocalDate> existingDates = existingStatistics.stream()
                .map(DashboardStatistics::getStatisticsDate)
                .collect(Collectors.toSet());

        List<LocalDate> missingDates = new ArrayList<>();

        for (LocalDate date = startDate;
             date.isBefore(today);
             date = date.plusDays(1)) {

            if (!existingDates.contains(date)) {
                missingDates.add(date);
            }
        }

        LocalDate aggregationStartDate = missingDates.isEmpty()
                ? today
                : missingDates.get(0);

        Map<LocalDate, EmployeeStatistics> aggregatedStatistics =
                employeeHistoricalService.aggregateStatisticsBetween(
                        aggregationStartDate, today
                );

        List<DashboardStatistics> newStatistics = new ArrayList<>();

        for (LocalDate date : missingDates) {

            EmployeeStatistics statistics =
                    aggregatedStatistics.get(date);

            newStatistics.add(
                    new DashboardStatistics(
                            statistics.totalEmployees(),
                            statistics.activeEmployees(),
                            statistics.resignedEmployees(),
                            null,
                            date
                    )
            );
        }

        EmployeeStatistics todayStatistics =
                aggregatedStatistics.get(today);

        long totalDepartments = departmentRepository.count();

        Optional<DashboardStatistics> existingTodayStatistics =
                existingStatistics.stream()
                        .filter(statistics ->
                                statistics.getStatisticsDate().equals(today))
                        .findFirst();

        if (existingTodayStatistics.isPresent()) {

            existingTodayStatistics.get().updateStatistics(
                    todayStatistics.totalEmployees(),
                    todayStatistics.activeEmployees(),
                    todayStatistics.resignedEmployees(),
                    totalDepartments
            );

        } else {

            newStatistics.add(
                    new DashboardStatistics(
                            todayStatistics.totalEmployees(),
                            todayStatistics.activeEmployees(),
                            todayStatistics.resignedEmployees(),
                            totalDepartments,
                            today
                    )
            );
        }

        if (!newStatistics.isEmpty()) {
            dashboardStatisticsRepository.saveAll(newStatistics);
        }

        return missingDates.size();
    }
}
