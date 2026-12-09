package discodeit.hrbank.demo.domain.dashboard.controller.api;

import discodeit.hrbank.demo.domain.employee.entity.EmployeeStatus;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

import java.time.LocalDate;

@Tag(name = "직원 관리", description = "직원 관리 API")
public interface DashboardApi {

    @Operation(
            summary = "직원 수 조회",
            description = "재직 상태와 입사일 기간에 따른 직원 수를 조회합니다."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "직원 수 조회 성공",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(
                                    implementation = Long.class,
                                    example = "100"
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "잘못된 요청 파라미터",
                    content = @Content
            )
    })
    Long countEmployees(
            @Parameter(description = "재직 상태")
            EmployeeStatus status,

            @Parameter(description = "입사일 시작일", example = "2026-12-01")
            LocalDate fromDate,

            @Parameter(description = "입사일 종료일 (기본값: 현재 날짜)",
                    example = "2026-12-09")
            LocalDate toDate
    );
}