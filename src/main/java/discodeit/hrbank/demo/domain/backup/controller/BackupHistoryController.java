package discodeit.hrbank.demo.domain.backup.controller;

import discodeit.hrbank.demo.domain.backup.dto.BackupHistoryDto;
import discodeit.hrbank.demo.domain.backup.service.BackupHistoryService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/backups")
public class BackupHistoryController {
    private final BackupHistoryService backupHistoryService;

    @PostMapping
    public ResponseEntity<BackupHistoryDto> createBackup(HttpServletRequest request) {

        return ResponseEntity.status(HttpStatus.OK).body(this.backupHistoryService.createBackup(this.extractClientIp(request)));
    }

    private String extractClientIp(HttpServletRequest request) {
        String ip = request.getHeader("X-Forwarded-For");
        if (ip != null && !ip.isEmpty() && !"unknown".equalsIgnoreCase(ip)) {
            return ip.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
