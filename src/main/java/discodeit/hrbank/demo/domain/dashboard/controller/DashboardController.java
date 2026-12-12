package discodeit.hrbank.demo.domain.dashboard.controller;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

import discodeit.hrbank.demo.domain.dashboard.controller.api.DashboardApi;
import discodeit.hrbank.demo.domain.dashboard.dto.EmployeeDistributionResponseDto;
import discodeit.hrbank.demo.domain.dashboard.dto.EmployeeTrendDto;
import discodeit.hrbank.demo.domain.dashboard.service.DashboardService;
import discodeit.hrbank.demo.domain.employee.entity.EmployeeStatus;
import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/employees")
public class DashboardController implements DashboardApi {

    private final DashboardService dashboardService;

    @Override
    @GetMapping("/count")
    public Long countEmployees(
            @RequestParam(required = false)
            EmployeeStatus status,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate fromDate,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate toDate
    ) {
        return dashboardService.countEmployees(status, fromDate, toDate);
    }

    @Override
    @GetMapping("/stats/distribution")
    public List<EmployeeDistributionResponseDto> getEmployeeDistribution(
            @RequestParam(defaultValue = "department")
            String groupBy,

            @RequestParam(defaultValue = "ACTIVE")
            EmployeeStatus status
    ) {
        return dashboardService.getEmployeeDistribution(groupBy, status);
    }

    @Override
    @GetMapping("/stats/trend")
    public List<EmployeeTrendDto> getEmployeeTrend(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate from,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate to,

            @RequestParam(defaultValue = "month")
            String unit
    ) {
        return dashboardService.getEmployeeTrend(from, to, unit);
    }
}
