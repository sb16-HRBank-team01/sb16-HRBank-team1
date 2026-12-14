package discodeit.hrbank.demo.domain.backup.controller;

import discodeit.hrbank.demo.domain.backup.controller.api.BackupHistoryControllerApi;
import discodeit.hrbank.demo.domain.backup.dto.BackupHistorySearchRequestDto;
import discodeit.hrbank.demo.domain.backup.dto.BackupResponseDto;
import discodeit.hrbank.demo.domain.backup.dto.CursorPageResponseBackupDto;
import discodeit.hrbank.demo.domain.backup.entity.BackupHistoryStatus;
import discodeit.hrbank.demo.domain.backup.service.BackupHistoryService;
import discodeit.hrbank.demo.domain.backup.service.BackupService;
import discodeit.hrbank.demo.domain.global.util.ClientIpExtractor;
import discodeit.hrbank.demo.global.exception.BusinessLogicException;
import discodeit.hrbank.demo.global.exception.ExceptionCode;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/backups")
public class BackupHistoryController implements BackupHistoryControllerApi {
    private final BackupService backupService;
    private final BackupHistoryService backupHistoryService;

    @PostMapping
    public ResponseEntity<BackupResponseDto> createBackup(HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.OK)
                .body(this.backupService.runManualBackup(ClientIpExtractor.extract(request)));
    }

    @GetMapping
    public ResponseEntity<CursorPageResponseBackupDto> findAllBackupHistories(
            @ModelAttribute BackupHistorySearchRequestDto requestDto) {
        BackupHistorySearchRequestDto request;

        try {
            request = BackupHistorySearchRequestDto.fromSearchParameters(requestDto);
        } catch (IllegalArgumentException e) {
            throw new BusinessLogicException(ExceptionCode.INVALID_REQUEST);
        }

        return ResponseEntity.ok(backupHistoryService.findAllBackupHistories(request));
    }

    @GetMapping("/latest")
    public ResponseEntity<?> findLatestBackup(
            @RequestParam(name = "status", required = false) String status) {
        BackupHistoryStatus backupStatus;

        try {
            backupStatus = status == null ?
                    BackupHistoryStatus.COMPLETED :
                    BackupHistoryStatus.valueOf(status);
        } catch (IllegalArgumentException e) {
            throw new BusinessLogicException(ExceptionCode.INVALID_REQUEST);
        }

        BackupResponseDto latestBackup = backupHistoryService.findLatestBackup(backupStatus);

        // 조회 결과가 없으면 빈 응답 본문 대신 JSON null을 반환한다.
        if (latestBackup == null) {
            return ResponseEntity.ok().contentType(MediaType.APPLICATION_JSON).body("null");
        }

        return ResponseEntity.ok(latestBackup);
    }
}