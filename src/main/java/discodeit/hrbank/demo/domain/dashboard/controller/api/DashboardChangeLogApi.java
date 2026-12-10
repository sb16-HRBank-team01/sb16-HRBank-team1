package discodeit.hrbank.demo.domain.dashboard.controller.api;

import discodeit.hrbank.demo.global.exception.ErrorResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

import java.time.Instant;

@Tag(name = "직원 정보 수정 이력 관리", description = "직원 정보 수정 이력 관리 API")
public interface DashboardChangeLogApi {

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
                            schema = @Schema(implementation = ErrorResponse.class),
                            examples = @ExampleObject(value = """
                                    {
                                        "timestamp": "2026-12-10T06:00:00Z",
                                        "status": 400,
                                        "message": "시작 일시는 종료 일시보다 늦을 수 없습니다.",
                                        "details": null
                                    }
                                    """)
                    )
            ),
            @ApiResponse(
                    responseCode = "500",
                    description = "서버 오류",
                    content = @Content(
                            schema = @Schema(implementation = ErrorResponse.class),
                            examples = @ExampleObject(value = """
                                    {
                                        "timestamp": "2026-12-10T06:00:00Z",
                                        "status": 500,
                                        "message": "서버 내부 오류가 발생했습니다.",
                                        "details": null
                                    }
                                    """)
                    )
            )
    })
    Long getChangeLogsCount(
            @Parameter(
                    description = "시작 일시 (기본값: 7일 전)",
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
}