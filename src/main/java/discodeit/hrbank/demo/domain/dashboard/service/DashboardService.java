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

    // 직원 수 변동 추이 조회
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

        // 기간별 집계 기준 날짜 계산
        List<LocalDate> targetDates = resolveTargetDates(
                resolvedFrom,
                resolvedTo,
                statisticsUnit
        );

        // 첫 번째 기간의 증감 계산을 위한 직전 기간 종료일
        LocalDate previousDate = getPeriodStart(
                resolvedFrom,
                statisticsUnit
        ).minusDays(1);

        List<LocalDate> requiredDates = new ArrayList<>();
        requiredDates.add(previousDate);
        requiredDates.addAll(targetDates);

        // 필요한 날짜별 직원 수 조회
        Map<LocalDate, Long> employeeCounts =
                loadEmployeeCounts(requiredDates);

        List<EmployeeTrendDto> result = new ArrayList<>();

        long previousCount = employeeCounts.get(previousDate);

        // 이전 시점 대비 증감 및 증감률 계산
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

    // 집계 단위 변환 및 검증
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

    // 집계 단위별 기본 조회 시작일 계산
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

    // 조회 기간 검증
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

    // 집계 기간 시작일 계산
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

    // 다음 집계 기간 시작일 계산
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

    // 기간별 집계 기준 날짜 계산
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

            // 종료일을 초과하지 않도록 처리
            LocalDate targetDate = periodEnd.isAfter(to)
                    ? to
                    : periodEnd;

            targetDates.add(targetDate);

            periodStart = nextPeriodStart;
        }

        return targetDates;
    }

    // 날짜별 직원 수 조회 및 누락 통계 복원
    private Map<LocalDate, Long> loadEmployeeCounts(
            List<LocalDate> requiredDates
    ) {
        LocalDate startDate = requiredDates.get(0);
        LocalDate endDate = requiredDates.get(requiredDates.size() - 1);

        Map<LocalDate, Long> employeeCounts = new HashMap<>();

        // 저장된 통계 데이터 일괄 조회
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

        // 집계에 필요한 날짜 중 통계가 누락된 날짜 확인
        List<LocalDate> missingDates = requiredDates.stream()
                .filter(date -> !employeeCounts.containsKey(date))
                .toList();

        // 누락된 날짜의 직원 상태만 복원 및 집계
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

    // 이전 시점 대비 직원 수 증감률 계산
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
