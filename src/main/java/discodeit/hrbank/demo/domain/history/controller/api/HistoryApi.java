package discodeit.hrbank.demo.domain.history.controller.api;

import discodeit.hrbank.demo.domain.history.dto.ChangeLogDetailResponseDto;
import org.springframework.http.ResponseEntity;

import java.time.Instant;

import discodeit.hrbank.demo.domain.global.dto.CursorPageResponseDto;
import discodeit.hrbank.demo.domain.history.dto.ChangeLogResponseDto;
import discodeit.hrbank.demo.global.exception.ErrorResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

@Tag(
        name = "직원 정보 수정 이력 관리",
        description = "직원 정보 수정 이력 관리 API"
)
public interface HistoryApi {

    @Operation(
            summary = "직원 정보 수정 이력 목록 조회",
            description = "직원 정보 수정 이력 목록을 조회합니다. "
                    + "상세 변경 내용은 포함되지 않습니다.",
            operationId = "getAllChangeLogs"
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "조회 성공"
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "잘못된 요청 또는 지원하지 않는 정렬 필드",
                    content = @Content(
                            schema = @Schema(
                                    implementation = ErrorResponse.class
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "500",
                    description = "서버 오류",
                    content = @Content(
                            schema = @Schema(
                                    implementation = ErrorResponse.class
                            )
                    )
            )
    })
    ResponseEntity<CursorPageResponseDto<ChangeLogResponseDto>> getAllChangeLogs(

            @Parameter(description = "대상 직원 사번", required = false)
            String employeeNumber,

            @Parameter(description = "이력 유형 (CREATED, UPDATED, DELETED)",
                    required = false)
            String type,

            @Parameter(description = "내용", required = false)
            String memo,

            @Parameter(description = "IP 주소", required = false)
            String ipAddress,

            @Parameter(description = "수정 일시(부터)", required = false)
            Instant atFrom,

            @Parameter(description = "수정 일시(까지)", required = false)
            Instant atTo,

            @Parameter(description = "이전 페이지 마지막 요소 ID",
                    required = false)
            Long idAfter,

            @Parameter(description = "커서 (이전 페이지의 마지막 ID)",
                    required = false)
            String cursor,

            @Parameter(description = "페이지 크기", required = false,
                    schema = @Schema(defaultValue = "10"))
            int size,

            @Parameter(description = "정렬 필드 (ipAddress, at)",
                    required = false,
                    schema = @Schema(defaultValue = "at"))
            String sortField,

            @Parameter(description = "정렬 방향 (asc, desc)",
                    required = false,
                    schema = @Schema(defaultValue = "desc"))
            String sortDirection
    );


    @Operation(
            summary = "수정 이력 건수 조회",
            description = "직원 정보 수정 이력 건수를 조회합니다. "
                    + "파라미터를 제공하지 않으면 최근 일주일 데이터를 반환합니다.",
            operationId = "getChangeLogsCount"
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "조회 성공",
                    content = @Content(
                            schema = @Schema(implementation = Long.class),
                            examples = @ExampleObject(value = "5")
                    )
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "잘못된 요청 또는 유효하지 않은 날짜 범위",
                    content = @Content(
                            schema = @Schema(
                                    implementation = ErrorResponse.class
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "500",
                    description = "서버 오류",
                    content = @Content(
                            schema = @Schema(
                                    implementation = ErrorResponse.class
                            )
                    )
            )
    })
    ResponseEntity<Long> getChangeLogsCount(

            @Parameter(
                    description = "시작 일시 (기본값: 종료 일시 기준 7일 전)",
                    required = false,
                    examples = @ExampleObject(
                            value = "2026-12-03T00:00:00Z"
                    )
            )
            Instant fromDate,

            @Parameter(
                    description = "종료 일시 (기본값: 현재)",
                    required = false,
                    examples = @ExampleObject(
                            value = "2026-12-10T00:00:00Z"
                    )
            )
            Instant toDate
    );

    @Operation(
            summary = "직원 정보 수정 이력 상세 조회",
            description = "직원 정보 수정 이력의 상세 정보를 조회합니다. 변경 상세 내용이 포함됩니다.",
            operationId = "getChangeLogDiffs"
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "조회 성공"
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "이력을 찾을 수 없음",
                    content = @Content(
                            schema = @Schema(implementation = ErrorResponse.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "500",
                    description = "서버 오류",
                    content = @Content(
                            schema = @Schema(implementation = ErrorResponse.class)
                    )
            )
    })
    ResponseEntity<ChangeLogDetailResponseDto> getChangeLogDiffs(
            @Parameter(description = "이력 ID", required = true, example = "1")
            Long id
    );
}
