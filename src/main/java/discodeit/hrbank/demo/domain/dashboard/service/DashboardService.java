package discodeit.hrbank.demo.domain.dashboard.service;

import discodeit.hrbank.demo.domain.dashboard.dto.EmployeeDistributionResponseDto;
import discodeit.hrbank.demo.domain.dashboard.mapper.DashboardMapper;
import discodeit.hrbank.demo.domain.employee.entity.EmployeeStatus;
import discodeit.hrbank.demo.domain.employee.repository.EmployeeRepository;
import discodeit.hrbank.demo.domain.employee.repository.projection.EmployeeDistributionProjection;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

@Service
@RequiredArgsConstructor
public class DashboardService {

    private final EmployeeRepository employeeRepository;
    private final DashboardMapper dashboardMapper;

    private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");

    @Transactional(readOnly = true)
    public Long countEmployees(
            EmployeeStatus status,
            LocalDate fromDate,
            LocalDate toDate
    ) {
        LocalDate resolvedToDate = (toDate != null) ? toDate : LocalDate.now(SEOUL);

        if (fromDate != null && fromDate.isAfter(resolvedToDate)) {
            throw new IllegalArgumentException("시작일은 종료일보다 늦을 수 없습니다.");
        }

        return employeeRepository.countEmployees(status, fromDate, resolvedToDate);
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
}
