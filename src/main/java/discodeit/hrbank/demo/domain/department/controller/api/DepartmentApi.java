package discodeit.hrbank.demo.domain.department.controller.api;

import discodeit.hrbank.demo.domain.department.dto.DepartmentResponseDto;
import discodeit.hrbank.demo.domain.global.dto.CursorPageResponseDto;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

import org.springframework.http.ResponseEntity;

@Tag(name = "부서 관리", description = "부서 관리 API")
public interface DepartmentApi {

    @Operation(
            summary = "부서 삭제",
            description = "소속 직원이 존재하지 않는 부서를 삭제합니다."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "204",
                    description = "부서 삭제 성공",
                    content = @Content
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "소속 직원이 존재하거나 잘못된 요청"
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "존재하지 않는 부서"
            )
    })
    ResponseEntity<Void> delete(
            @Parameter(
                    description = "삭제할 부서 ID",
                    example = "1",
                    required = true
            )
            Long id
    );

    @Operation(
            summary = "부서 목록 조회",
            description = "부서 검색, 정렬 및 커서 기반 페이지네이션을 제공합니다."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "부서 목록 조회 성공"
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "잘못된 조회 조건",
                    content = @Content
            )
    })
    ResponseEntity<CursorPageResponseDto<DepartmentResponseDto>> findAll(

            @Parameter(
                    description = "부서명 또는 설명 부분 일치 검색",
                    example = "개발"
            )
            String nameOrDescription,

            @Parameter(
                    description = "정렬 기준",
                    schema = @Schema(
                            allowableValues = {"name", "establishedDate"},
                            defaultValue = "establishedDate"
                    )
            )
            String sortField,

            @Parameter(
                    description = "정렬 방향",
                    schema = @Schema(
                            allowableValues = {"ASC", "DESC"},
                            defaultValue = "ASC"
                    )
            )
            String sortDirection,

            @Parameter(
                    description = "이전 페이지 마지막 데이터의 정렬 값",
                    example = "2026-12-10"
            )
            String cursor,

            @Parameter(
                    description = "이전 페이지 마지막 부서 ID",
                    example = "10"
            )
            Long idAfter,

            @Parameter(
                    description = "페이지 크기",
                    schema = @Schema(
                            defaultValue = "10",
                            minimum = "1",
                            maximum = "100"
                    )
            )
            Integer size
    );
}