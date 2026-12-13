package discodeit.hrbank.demo.domain.history.controller;

import discodeit.hrbank.demo.domain.history.dto.ChangeLogDetailResponseDto;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;

import discodeit.hrbank.demo.domain.global.dto.CursorPageResponseDto;
import discodeit.hrbank.demo.domain.history.controller.api.HistoryApi;
import discodeit.hrbank.demo.domain.history.dto.ChangeLogResponseDto;
import discodeit.hrbank.demo.domain.history.dto.ChangeLogSearchRequestDto;
import discodeit.hrbank.demo.domain.history.service.HistoryService;
import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/change-logs")
public class HistoryController implements HistoryApi {

    private final HistoryService historyService;

    @Override
    @GetMapping
    public ResponseEntity<CursorPageResponseDto<ChangeLogResponseDto>> getAllChangeLogs(
            @RequestParam(name = "employeeNumber", required = false) String employeeNumber,
            @RequestParam(name = "type", required = false) String type,
            @RequestParam(name = "memo", required = false) String memo,
            @RequestParam(name = "ipAddress", required = false) String ipAddress,
            @RequestParam(name = "atFrom", required = false) Instant atFrom,
            @RequestParam(name = "atTo", required = false) Instant atTo,
            @RequestParam(name = "idAfter", required = false) Long idAfter,
            @RequestParam(name = "cursor", required = false) String cursor,
            @RequestParam(name = "size", defaultValue = "10") int size,
            @RequestParam(name = "sortField", defaultValue = "at") String sortField,
            @RequestParam(name = "sortDirection", defaultValue = "desc") String sortDirection
    ) {
        ChangeLogSearchRequestDto request;

        try {
            request = ChangeLogSearchRequestDto.fromSearchParameters(
                    employeeNumber, type, memo, ipAddress,
                    atFrom, atTo, idAfter, cursor,
                    size, sortField, sortDirection
            );
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, e.getMessage(), e);
        }

        return ResponseEntity.ok(
                historyService.findAllChangeLogs(request));
    }

    @Override
    @GetMapping("/count")
    public ResponseEntity<Long> getChangeLogsCount(
            @RequestParam(name = "fromDate", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            Instant fromDate,

            @RequestParam(name = "toDate", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            Instant toDate
    ) {
        return ResponseEntity.ok(
                historyService.countChangeLogs(fromDate, toDate));
    }
    @Override
    @GetMapping("/{id}")
    public ResponseEntity<ChangeLogDetailResponseDto> getChangeLogDiffs(
            @PathVariable("id") Long id
    ) {
        return ResponseEntity.ok(historyService.findChangeLogDetail(id));
    }
}