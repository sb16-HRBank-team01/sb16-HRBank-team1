package discodeit.hrbank.demo.domain.backup.controller;

import discodeit.hrbank.demo.domain.backup.dto.BackupResponseDto;
import discodeit.hrbank.demo.domain.backup.dto.BackupHistorySearchRequestDto;
import discodeit.hrbank.demo.domain.backup.dto.CursorPageResponseBackupDto;
import discodeit.hrbank.demo.domain.backup.entity.BackupHistoryStatus;
import discodeit.hrbank.demo.domain.backup.service.BackupHistoryService;
import discodeit.hrbank.demo.domain.backup.service.BackupService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/backups")
public class BackupHistoryController {
    private final BackupService backupService;
    private final BackupHistoryService backupHistoryService;

    @PostMapping
    public ResponseEntity<BackupResponseDto> createBackup(HttpServletRequest request) {

        return ResponseEntity.status(HttpStatus.OK).body(this.backupService.runManualBackup(this.extractClientIp(request)));
    }

    private String extractClientIp(HttpServletRequest request) {
        String ip = request.getHeader("X-Forwarded-For");
        if (ip != null && !ip.isEmpty() && !"unknown".equalsIgnoreCase(ip)) {
            return ip.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }

    @GetMapping
    public ResponseEntity<CursorPageResponseBackupDto> findAllBackupHistories(
            @RequestParam(name = "worker", required = false)
            String worker,

            @RequestParam(name = "status", required = false)
            String status,

            @RequestParam(name = "startedAtFrom", required = false)
            Instant startedAtFrom,

            @RequestParam(name = "startedAtTo", required = false)
            Instant startedAtTo,

            @RequestParam(name = "idAfter", required = false)
            Long idAfter,

            @RequestParam(name = "cursor", required = false)
            String cursor,

            @RequestParam(name = "size", defaultValue = "10")
            int size,

            @RequestParam(name = "sortField", defaultValue = "startedAt")
            String sortField,

            @RequestParam(name = "sortDirection", defaultValue = "DESC")
            String sortDirection
    ) {
        BackupHistorySearchRequestDto request;

        try {
            request = BackupHistorySearchRequestDto.fromSearchParameters(
                    worker,
                    status,
                    startedAtFrom,
                    startedAtTo,
                    idAfter,
                    cursor,
                    size,
                    sortField,
                    sortDirection
            );
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    e.getMessage(),
                    e
            );
        }

        return ResponseEntity.ok(
                backupHistoryService.findAllBackupHistories(request)
        );
    }

    @GetMapping("/latest")
    public ResponseEntity<?> findLatestBackup(
            @RequestParam(name = "status", required = false)
            String status
    ) {
        BackupHistoryStatus backupStatus;

        try {
            backupStatus = status == null
                    ? BackupHistoryStatus.COMPLETED
                    : BackupHistoryStatus.valueOf(status);
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "유효하지 않은 백업 상태입니다.",
                    e
            );
        }

        BackupResponseDto latestBackup =
                backupHistoryService.findLatestBackup(backupStatus);

        // 조회 결과가 없으면 빈 응답 본문 대신 JSON null을 반환한다.
        if (latestBackup == null) {
            return ResponseEntity.ok()
                    .contentType(MediaType.APPLICATION_JSON)
                    .body("null");
        }

        return ResponseEntity.ok(latestBackup);
    }
}