package discodeit.hrbank.demo.domain.dashboard.service;

import discodeit.hrbank.demo.domain.dashboard.dto.EmployeeDistributionResponseDto;
import discodeit.hrbank.demo.domain.dashboard.mapper.DashboardMapper;
import discodeit.hrbank.demo.domain.employee.entity.EmployeeStatus;
import discodeit.hrbank.demo.domain.employee.repository.EmployeeRepository;
import discodeit.hrbank.demo.domain.employee.repository.projection.EmployeeDistributionProjection;
import discodeit.hrbank.demo.domain.history.repository.EmployeeChangeHistoryRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
@RequiredArgsConstructor
public class DashboardService {

    private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");

    private final EmployeeRepository employeeRepository;
    private final DashboardMapper dashboardMapper;
    private final EmployeeChangeHistoryRepository employeeChangeHistoryRepository;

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
            throw new IllegalArgumentException(
                    "시작일은 종료일보다 늦을 수 없습니다."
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
                    default -> throw new IllegalArgumentException(
                            "지원하지 않는 그룹화 기준입니다."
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
                            Math.round((double) count / totalCount * 1000) / 10.0;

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
            throw new IllegalArgumentException(
                    "시작 일시는 종료 일시보다 늦을 수 없습니다."
            );
        }

        return employeeChangeHistoryRepository.countByCreatedAtBetween(
                resolvedFromDate,
                resolvedToDate
        );
    }
}