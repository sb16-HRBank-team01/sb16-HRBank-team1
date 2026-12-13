package discodeit.hrbank.demo.domain.dashboard.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import discodeit.hrbank.demo.domain.dashboard.dto.EmployeeDistributionResponseDto;
import discodeit.hrbank.demo.domain.dashboard.dto.EmployeeStatistics;
import discodeit.hrbank.demo.domain.dashboard.dto.EmployeeTrendDto;
import discodeit.hrbank.demo.domain.dashboard.entity.DashboardStatistics;
import discodeit.hrbank.demo.domain.dashboard.entity.StatisticsUnit;
import discodeit.hrbank.demo.domain.dashboard.mapper.DashboardMapper;
import discodeit.hrbank.demo.domain.dashboard.repository.DashboardStatisticsRepository;
import discodeit.hrbank.demo.domain.employee.entity.EmployeeStatus;
import discodeit.hrbank.demo.domain.employee.repository.EmployeeRepository;
import discodeit.hrbank.demo.domain.employee.repository.projection.EmployeeDistributionProjection;
import discodeit.hrbank.demo.domain.history.repository.EmployeeChangeHistoryRepository;
import discodeit.hrbank.demo.global.exception.BusinessLogicException;
import discodeit.hrbank.demo.global.exception.ExceptionCode;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class DashboardService {

    private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");

    private final EmployeeRepository employeeRepository;
    private final DashboardMapper dashboardMapper;
    private final EmployeeChangeHistoryRepository employeeChangeHistoryRepository;
    private final DashboardStatisticsRepository dashboardStatisticsRepository;
    private final EmployeeHistoricalService employeeHistoricalService;

    @Transactional(readOnly = true)
    public Long countEmployees(
            EmployeeStatus status,
            LocalDate fromDate,
            LocalDate toDate
    ) {
        LocalDate resolvedToDate = (toDate != null)
                ? toDate
                : LocalDate.now(SEOUL);

        if (fromDate != null && fromDate.isAfter(resolvedToDate)) {
            throw new BusinessLogicException(
                    ExceptionCode.INVALID_DATE_RANGE
            );
        }

        return employeeRepository.countEmployees(
                status, fromDate, resolvedToDate
        );
    }

    @Transactional(readOnly = true)
    public List<EmployeeDistributionResponseDto> getEmployeeDistribution(
            String groupBy,
            EmployeeStatus status
    ) {
        List<EmployeeDistributionProjection> distributions =
                switch (groupBy) {
                    case "department" -> employeeRepository.countByDepartment(status);
                    case "position" -> employeeRepository.countByPosition(status);
                    default -> throw new BusinessLogicException(
                            ExceptionCode.INVALID_GROUP_BY
                    );
                };

        long totalCount = distributions.stream()
                .mapToLong(EmployeeDistributionProjection::getEmployeeCount)
                .sum();

        if (totalCount == 0) {
            return List.of();
        }

        return distributions.stream()
                .map(distribution -> {
                    long count = distribution.getEmployeeCount();

                    double percentage =
                            Math.round((double) count / totalCount * 1000)
                                    / 10.0;

                    return dashboardMapper.toEmployeeDistributionResponseDto(
                            distribution,
                            percentage
                    );
                })
                .toList();
    }

    @Transactional(readOnly = true)
    public Long countChangeLogs(
            Instant fromDate,
            Instant toDate
    ) {
        Instant now = Instant.now();

        Instant resolvedFromDate = (fromDate != null)
                ? fromDate
                : now.minus(7, ChronoUnit.DAYS);

        Instant resolvedToDate = (toDate != null)
                ? toDate
                : now;

        if (resolvedFromDate.isAfter(resolvedToDate)) {
            throw new BusinessLogicException(
                    ExceptionCode.INVALID_DATE_TIME_RANGE
            );
        }

        return employeeChangeHistoryRepository.countByCreatedAtBetween(
                resolvedFromDate,
                resolvedToDate
        );
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public List<EmployeeTrendDto> getEmployeeTrend(
            LocalDate from,
            LocalDate to,
            String unit
    ) {
        LocalDate today = LocalDate.now(SEOUL);

        StatisticsUnit statisticsUnit = resolveStatisticsUnit(unit);

        LocalDate resolvedTo = to != null ? to : today;

        LocalDate resolvedFrom = from != null
                ? from
                : resolveDefaultFrom(resolvedTo, statisticsUnit);

        validateTrendDateRange(resolvedFrom, resolvedTo, today);

        List<LocalDate> targetDates = resolveTargetDates(
                resolvedFrom,
                resolvedTo,
                statisticsUnit
        );

        LocalDate previousDate = getPeriodStart(
                resolvedFrom,
                statisticsUnit
        ).minusDays(1);

        List<LocalDate> requiredDates = new ArrayList<>();
        requiredDates.add(previousDate);
        requiredDates.addAll(targetDates);

        Map<LocalDate, Long> employeeCounts =
                loadEmployeeCounts(requiredDates, today);

        List<EmployeeTrendDto> result = new ArrayList<>();

        long previousCount = employeeCounts.get(previousDate);

        for (LocalDate date : targetDates) {
            long count = employeeCounts.get(date);
            long change = count - previousCount;

            double changeRate = calculateChangeRate(
                    change,
                    previousCount
            );

            result.add(new EmployeeTrendDto(
                    date,
                    count,
                    change,
                    changeRate
            ));

            previousCount = count;
        }

        return result;
    }

    private StatisticsUnit resolveStatisticsUnit(String unit) {
        if (unit == null) {
            return StatisticsUnit.MONTH;
        }

        try {
            return StatisticsUnit.valueOf(
                    unit.toUpperCase(Locale.ROOT)
            );
        } catch (IllegalArgumentException e) {
            throw new BusinessLogicException(
                    ExceptionCode.INVALID_STATISTICS_UNIT
            );
        }
    }

    private LocalDate resolveDefaultFrom(
            LocalDate to,
            StatisticsUnit unit
    ) {
        LocalDate periodStart = getPeriodStart(to, unit);

        return switch (unit) {
            case DAY -> periodStart.minusDays(11);
            case WEEK -> periodStart.minusWeeks(11);
            case MONTH -> periodStart.minusMonths(11);
            case QUARTER -> periodStart.minusMonths(33);
            case YEAR -> periodStart.minusYears(11);
        };
    }

    private void validateTrendDateRange(
            LocalDate from,
            LocalDate to,
            LocalDate today
    ) {
        if (from.isAfter(to)) {
            throw new BusinessLogicException(
                    ExceptionCode.INVALID_DATE_RANGE
            );
        }

        if (from.isAfter(today) || to.isAfter(today)) {
            throw new BusinessLogicException(
                    ExceptionCode.INVALID_STATISTICS_DATE
            );
        }
    }

    private LocalDate getPeriodStart(
            LocalDate date,
            StatisticsUnit unit
    ) {
        return switch (unit) {
            case DAY -> date;

            case WEEK -> date.with(
                    TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)
            );

            case MONTH -> date.withDayOfMonth(1);

            case QUARTER -> date
                    .withDayOfMonth(1)
                    .withMonth(
                            ((date.getMonthValue() - 1) / 3) * 3 + 1
                    );

            case YEAR -> date.withDayOfYear(1);
        };
    }

    private LocalDate getNextPeriodStart(
            LocalDate periodStart,
            StatisticsUnit unit
    ) {
        return switch (unit) {
            case DAY -> periodStart.plusDays(1);
            case WEEK -> periodStart.plusWeeks(1);
            case MONTH -> periodStart.plusMonths(1);
            case QUARTER -> periodStart.plusMonths(3);
            case YEAR -> periodStart.plusYears(1);
        };
    }

    private List<LocalDate> resolveTargetDates(
            LocalDate from,
            LocalDate to,
            StatisticsUnit unit
    ) {
        List<LocalDate> targetDates = new ArrayList<>();

        LocalDate periodStart = getPeriodStart(from, unit);

        while (!periodStart.isAfter(to)) {
            LocalDate nextPeriodStart =
                    getNextPeriodStart(periodStart, unit);

            LocalDate periodEnd = nextPeriodStart.minusDays(1);

            LocalDate targetDate = periodEnd.isAfter(to)
                    ? to
                    : periodEnd;

            targetDates.add(targetDate);

            periodStart = nextPeriodStart;
        }

        return targetDates;
    }

    private Map<LocalDate, Long> loadEmployeeCounts(
            List<LocalDate> requiredDates,
            LocalDate today
    ) {
        Map<LocalDate, Long> employeeCounts = new HashMap<>();

        if (requiredDates.contains(today)) {
            long currentCount =
                    employeeRepository.countEmployeesByStatusesAndHireDate(
                            List.of(
                                    EmployeeStatus.ACTIVE,
                                    EmployeeStatus.ON_LEAVE
                            ),
                            today
                    );

            employeeCounts.put(today, currentCount);
        }

        List<LocalDate> pastDates = requiredDates.stream()
                .filter(date -> date.isBefore(today))
                .toList();

        if (pastDates.isEmpty()) {
            return employeeCounts;
        }

        LocalDate startDate = pastDates.get(0);
        LocalDate endDate = pastDates.get(pastDates.size() - 1);

        List<DashboardStatistics> statistics =
                dashboardStatisticsRepository
                        .findByStatisticsDateBetweenOrderByStatisticsDateAsc(
                                startDate,
                                endDate
                        );

        for (DashboardStatistics statistic : statistics) {
            employeeCounts.put(
                    statistic.getStatisticsDate(),
                    statistic.getTotalEmployees()
                            - statistic.getResignedEmployees()
            );
        }

        List<LocalDate> missingDates = pastDates.stream()
                .filter(date -> !employeeCounts.containsKey(date))
                .toList();

        if (!missingDates.isEmpty()) {
            Map<LocalDate, EmployeeStatistics> restoredStatistics =
                    employeeHistoricalService.aggregateStatisticsAtDates(
                            missingDates
                    );

            for (LocalDate date : missingDates) {
                employeeCounts.put(
                        date,
                        restoredStatistics.get(date).countableEmployees()
                );
            }
        }

        return employeeCounts;
    }

    private double calculateChangeRate(
            long change,
            long previousCount
    ) {
        if (previousCount == 0) {
            return 0.0;
        }

        return BigDecimal.valueOf(change)
                .multiply(BigDecimal.valueOf(100))
                .divide(
                        BigDecimal.valueOf(previousCount),
                        1,
                        RoundingMode.HALF_UP
                )
                .doubleValue();
    }
}
