package discodeit.hrbank.demo.domain.dashboard.controller.api;

import java.time.LocalDate;
import java.util.List;

import discodeit.hrbank.demo.domain.dashboard.dto.EmployeeDistributionResponseDto;
import discodeit.hrbank.demo.domain.dashboard.dto.EmployeeTrendDto;
import discodeit.hrbank.demo.domain.employee.entity.EmployeeStatus;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

@Tag(name = "직원 관리", description = "직원 관리 API")
public interface DashboardApi {

    @Operation(
            operationId = "getEmployeeCount",
            summary = "직원 수 조회",
            description = "지정된 조건에 맞는 직원 수를 조회합니다. 상태 필터링 및 입사일 기간 필터링이 가능합니다."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "조회 성공",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(
                                    type = "integer",
                                    format = "int64",
                                    example = "100"
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "잘못된 요청",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(type = "object"),
                            examples = @ExampleObject(value = """
                                    {
                                        "timestamp": "2025-03-06T05:39:06.152068Z",
                                        "status": 400,
                                        "message": "잘못된 요청입니다.",
                                        "details": "유효하지 않은 날짜 범위입니다."
                                    }
                                    """)
                    )
            ),
            @ApiResponse(
                    responseCode = "500",
                    description = "서버 오류",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(type = "object"),
                            examples = @ExampleObject(value = """
                                    {
                                        "timestamp": "2025-03-06T05:39:06.152068Z",
                                        "status": 500,
                                        "message": "서버 내부 오류가 발생했습니다.",
                                        "details": "직원 수 조회 중 오류가 발생했습니다."
                                    }
                                    """)
                    )
            )
    })
    Long countEmployees(
            @Parameter(
                    description = "직원 상태 (재직중, 휴직중, 퇴사)",
                    required = false,
                    schema = @Schema(
                            allowableValues = {"ACTIVE", "ON_LEAVE", "RESIGNED"}
                    )
            )
            EmployeeStatus status,

            @Parameter(
                    description = "입사일 시작 (지정 시 해당 기간 내 입사한 직원 수 조회, 미지정 시 전체 직원 수 조회)",
                    required = false,
                    schema = @Schema(type = "string", format = "date"),
                    example = "2026-12-01"
            )
            LocalDate fromDate,

            @Parameter(
                    description = "입사일 종료 (fromDate와 함께 사용, 기본값: 현재 일시)",
                    required = false,
                    schema = @Schema(type = "string", format = "date"),
                    example = "2026-12-10"
            )
            LocalDate toDate
    );

    @Operation(
            operationId = "getDistribution",
            summary = "직원 분포 조회",
            description = "지정된 기준으로 그룹화된 직원 분포를 조회합니다."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "조회 성공",
                    content = @Content(
                            mediaType = "application/json",
                            array = @ArraySchema(
                                    schema = @Schema(
                                            implementation = EmployeeDistributionResponseDto.class
                                    )
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "잘못된 요청 또는 지원하지 않는 그룹화 기준",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(type = "object"),
                            examples = @ExampleObject(value = """
                                    {
                                        "timestamp": "2025-03-06T05:39:06.152068Z",
                                        "status": 400,
                                        "message": "잘못된 요청입니다.",
                                        "details": "지원하지 않는 그룹화 기준입니다."
                                    }
                                    """)
                    )
            ),
            @ApiResponse(
                    responseCode = "500",
                    description = "서버 오류",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(type = "object"),
                            examples = @ExampleObject(value = """
                                    {
                                        "timestamp": "2025-03-06T05:39:06.152068Z",
                                        "status": 500,
                                        "message": "서버 내부 오류가 발생했습니다.",
                                        "details": "직원 분포 조회 중 오류가 발생했습니다."
                                    }
                                    """)
                    )
            )
    })
    List<EmployeeDistributionResponseDto> getEmployeeDistribution(
            @Parameter(
                    description = "그룹화 기준 (department: 부서별, position: 직무별, 기본값: department)",
                    required = false,
                    schema = @Schema(
                            type = "string",
                            allowableValues = {"department", "position"},
                            defaultValue = "department"
                    )
            )
            String groupBy,

            @Parameter(
                    description = "직원 상태 (재직중, 휴직중, 퇴사, 기본값: 재직중)",
                    required = false,
                    schema = @Schema(
                            type = "string",
                            allowableValues = {"ACTIVE", "ON_LEAVE", "RESIGNED"},
                            defaultValue = "ACTIVE"
                    )
            )
            EmployeeStatus status
    );

    @Operation(
            operationId = "getTrend",
            summary = "직원 수 추이 조회",
            description = "지정된 기간 및 시간 단위로 그룹화된 직원 수 추이를 조회합니다. 파라미터를 제공하지 않으면 최근 12개월 데이터를 월 단위로 반환합니다."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "조회 성공",
                    content = @Content(
                            mediaType = "application/json",
                            array = @ArraySchema(
                                    schema = @Schema(
                                            implementation = EmployeeTrendDto.class
                                    )
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "잘못된 요청 또는 지원하지 않는 시간 단위",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(type = "object"),
                            examples = @ExampleObject(value = """
                                    {
                                        "timestamp": "2025-03-06T05:39:06.152068Z",
                                        "status": 400,
                                        "message": "잘못된 요청입니다.",
                                        "details": "지원하지 않는 통계 집계 단위입니다."
                                    }
                                    """)
                    )
            ),
            @ApiResponse(
                    responseCode = "500",
                    description = "서버 오류",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(type = "object"),
                            examples = @ExampleObject(value = """
                                    {
                                        "timestamp": "2025-03-06T05:39:06.152068Z",
                                        "status": 500,
                                        "message": "서버 내부 오류가 발생했습니다.",
                                        "details": "직원 수 추이 조회 중 오류가 발생했습니다."
                                    }
                                    """)
                    )
            )
    })
    List<EmployeeTrendDto> getEmployeeTrend(
            @Parameter(
                    description = "시작 일시 (기본값: 종료일 기준 최근 12개 집계 기간의 시작일)",
                    required = false,
                    schema = @Schema(type = "string", format = "date"),
                    example = "2026-01-01"
            )
            LocalDate from,

            @Parameter(
                    description = "종료 일시 (기본값: 현재)",
                    required = false,
                    schema = @Schema(type = "string", format = "date"),
                    example = "2026-12-12"
            )
            LocalDate to,

            @Parameter(
                    description = "시간 단위 (day, week, month, quarter, year, 기본값: month)",
                    required = false,
                    schema = @Schema(
                            allowableValues = {
                                    "day", "week", "month", "quarter", "year"
                            },
                            defaultValue = "month"
                    )
            )
            String unit
    );
}
