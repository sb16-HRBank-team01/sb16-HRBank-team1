package discodeit.hrbank.demo.domain.backup.controller.api;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import discodeit.hrbank.demo.domain.backup.dto.BackupHistorySearchRequestDto;
import discodeit.hrbank.demo.domain.backup.dto.BackupResponseDto;
import discodeit.hrbank.demo.domain.backup.dto.CursorPageResponseBackupDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;

@Tag(name = "백업 데이터", description = "백업 데이터 관리")
public interface BackupHistoryControllerApi {
    @Operation(summary = "백업 데이터 생성")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "백업 데이터 생성 성공"),
            @ApiResponse(responseCode = "400", description = "잘못된 요청 형식"),
            @ApiResponse(responseCode = "409", description = "이미 진행 중인 백업이 있음"),
            @ApiResponse(responseCode = "500", description = "서버 내부 오류")
    })
    @PostMapping
    ResponseEntity<BackupResponseDto> createBackup(
            HttpServletRequest request
    );

    @Operation(summary = "백업 데이터 목록 조회")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "백업 데이터 조회 성공"),
            @ApiResponse(responseCode = "400", description = "지원하지 않는 정렬 필드"),
            @ApiResponse(responseCode = "500", description = "서버 내부 오류")
    })
    @GetMapping
    ResponseEntity<CursorPageResponseBackupDto> findAllBackupHistories(@ModelAttribute BackupHistorySearchRequestDto requestDto);

    @Operation(summary = "최근 데이터 백업 정보 조회")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "백업 데이터 조회 성공"),
            @ApiResponse(responseCode = "400", description = "유효하지 않은 백업 상태"),
            @ApiResponse(responseCode = "500", description = "서버 내부 오류")
    })
    @GetMapping("/latest")
    ResponseEntity<?> findLatestBackup(@RequestParam(name = "status", required = false) String status);
}
