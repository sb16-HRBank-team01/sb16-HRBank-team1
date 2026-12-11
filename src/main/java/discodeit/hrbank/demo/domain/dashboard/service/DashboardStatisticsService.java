package discodeit.hrbank.demo.domain.dashboard.service;

import discodeit.hrbank.demo.domain.dashboard.dto.EmployeeHistoricalState;
import discodeit.hrbank.demo.domain.dashboard.entity.DashboardStatistics;
import discodeit.hrbank.demo.domain.dashboard.repository.DashboardStatisticsRepository;
import discodeit.hrbank.demo.domain.department.repository.DepartmentRepository;
import discodeit.hrbank.demo.domain.employee.entity.EmployeeStatus;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class DashboardStatisticsService {

    private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");

    private final DashboardStatisticsRepository dashboardStatisticsRepository;
    private final EmployeeHistoricalService employeeHistoricalService;
    private final DepartmentRepository departmentRepository;

    // 특정 날짜의 통계 데이터 저장 및 갱신
    @Transactional(isolation = Isolation.REPEATABLE_READ)
    public DashboardStatistics refreshStatistics(LocalDate statisticsDate) {

        // 특정 날짜의 직원 상태 복원
        List<EmployeeHistoricalState> employees =
                employeeHistoricalService.restoreEmployeesAt(statisticsDate)
                        .stream()
                        .filter(employee ->
                                !employee.hireDate().isAfter(statisticsDate))
                        .toList();

        long totalEmployees = employees.size();

        long activeEmployees = employees.stream()
                .filter(employee ->
                        employee.status() == EmployeeStatus.ACTIVE)
                .count();

        long resignedEmployees = employees.stream()
                .filter(employee ->
                        employee.status() == EmployeeStatus.RESIGNED)
                .count();

        // 기존 통계 데이터 조회
        Optional<DashboardStatistics> existingStatistics =
                dashboardStatisticsRepository
                        .findByStatisticsDate(statisticsDate);

        // 과거 부서 수는 기존에 저장된 값이 있다면 유지
        Long totalDepartments = existingStatistics
                .map(DashboardStatistics::getTotalDepartments)
                .orElse(null);

        // 오늘의 통계인 경우 현재 부서 수 조회
        if (statisticsDate.equals(LocalDate.now(SEOUL))) {
            totalDepartments = departmentRepository.count();
        }

        // 기존 통계 데이터 갱신
        if (existingStatistics.isPresent()) {

            DashboardStatistics statistics = existingStatistics.get();

            statistics.updateStatistics(
                    totalEmployees,
                    activeEmployees,
                    resignedEmployees,
                    totalDepartments
            );

            return statistics;
        }

        // 통계 데이터 신규 저장
        DashboardStatistics statistics = new DashboardStatistics(
                totalEmployees,
                activeEmployees,
                resignedEmployees,
                totalDepartments,
                statisticsDate
        );

        return dashboardStatisticsRepository.save(statistics);
    }
}
