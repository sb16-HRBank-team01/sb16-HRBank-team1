package discodeit.hrbank.demo.domain.dashboard.controller;

import discodeit.hrbank.demo.domain.dashboard.controller.api.DashboardChangeLogApi;
import discodeit.hrbank.demo.domain.dashboard.service.DashboardService;

import lombok.RequiredArgsConstructor;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/change-logs")
public class DashboardChangeLogController implements DashboardChangeLogApi {

    private final DashboardService dashboardService;

    @Override
    @GetMapping("/count")
    public Long getChangeLogsCount(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            Instant fromDate,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            Instant toDate
    ) {
        return dashboardService.countChangeLogs(fromDate, toDate);
    }
}
