package discodeit.hrbank.demo.domain.employee.controller.api;

import io.swagger.v3.oas.annotations.Parameter;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;

import discodeit.hrbank.demo.domain.employee.dto.EmployeeCreateRequestDto;
import discodeit.hrbank.demo.domain.employee.dto.EmployeeResponseDto;
import discodeit.hrbank.demo.domain.employee.dto.EmployeeUpdateRequestDto;
import discodeit.hrbank.demo.domain.global.dto.CursorPageResponseDto;
import discodeit.hrbank.demo.global.exception.ErrorResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Encoding;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

@Tag(name = "직원 관리", description = "직원 관리 API")
public interface EmployeeControllerApi {

    @Operation(
            summary = "직원 등록",
            requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    content = @Content(
                            mediaType = MediaType.MULTIPART_FORM_DATA_VALUE,
                            encoding = @Encoding(
                                    name = "employee",
                                    contentType = MediaType.APPLICATION_JSON_VALUE
                            )
                    )
            )
    )
    @ApiResponse(
            responseCode = "201",
            description = "직원 등록 성공"
    )
    @ApiResponse(
            responseCode = "400",
            description = "잘못된 직원 등록 또는 프로필 이미지 저장 요청",
            content = @Content(
                    mediaType = "application/json",
                    schema = @Schema(implementation = ErrorResponse.class)
            )
    )
    @ApiResponse(
            responseCode = "404",
            description = "부서 또는 프로필 이미지 정보를 찾을 수 없음",
            content = @Content(
                    mediaType = "application/json",
                    schema = @Schema(implementation = ErrorResponse.class)
            )
    )
    @ApiResponse(
            responseCode = "500",
            description = "프로필 이미지 읽기 또는 저장 실패 등 서버 내부 오류",
            content = @Content(
                    mediaType = "application/json",
                    schema = @Schema(implementation = ErrorResponse.class)
            )
    )
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    ResponseEntity<EmployeeResponseDto> createEmployee(
            @Valid
            @RequestPart("employee") EmployeeCreateRequestDto employeeCreateRequestDto,

            @RequestPart(value = "profileImage", required = false) MultipartFile profileImage,

            HttpServletRequest request
    );


    @Operation(summary = "직원 상세 조회")
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "조회 성공"
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "직원을 찾을 수 없음"
            ),
            @ApiResponse(
                    responseCode = "500",
                    description = "서버 오류"
            )
    })
    @GetMapping("/{id}")
    ResponseEntity<EmployeeResponseDto> findEmployee(
            @PathVariable Long id
    );

    @Operation(summary = "직원 목록 조회")
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "조회 성공"
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "잘못된 요청"
            ),
            @ApiResponse(
                    responseCode = "500",
                    description = "서버 오류"
            )
    })
    @GetMapping
    ResponseEntity<CursorPageResponseDto<EmployeeResponseDto>> findAllEmployees(
            @RequestParam(required = false) String nameOrEmail,
            @RequestParam(required = false) String employeeNumber,
            @RequestParam(required = false) String departmentName,
            @RequestParam(required = false) String position,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hireDateFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hireDateTo,
            @RequestParam(required = false) String status,
            @Parameter(description = "이전 페이지 마지막 직원 ID. nextCursor 사용 시 생략 가능하며 기존 정렬값 사용 시 필수")
            @RequestParam(required = false) Long idAfter,
            @Parameter(description = "이전 응답의 nextCursor를 그대로 전달합니다. 정렬 조건 변경 시 생략합니다.")
            @RequestParam(required = false) String cursor,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "name") String sortField,
            @RequestParam(defaultValue = "asc") String sortDirection
    );

    @Operation(
            summary = "직원 정보 수정",
            requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    content = @Content(
                            mediaType = MediaType.MULTIPART_FORM_DATA_VALUE,
                            encoding = @Encoding(
                                    name = "employee",
                                    contentType = MediaType.APPLICATION_JSON_VALUE
                            )
                    )
            )
    )
    @ApiResponse(
            responseCode = "200",
            description = "직원 정보 수정 성공"
    )
    @ApiResponse(
            responseCode = "400",
            description = "잘못된 직원 수정 또는 프로필 이미지 변경 요청",
            content = @Content(
                    mediaType = "application/json",
                    schema = @Schema(implementation = ErrorResponse.class)
            )
    )
    @ApiResponse(
            responseCode = "404",
            description = "직원, 부서 또는 프로필 이미지 정보를 찾을 수 없음",
            content = @Content(
                    mediaType = "application/json",
                    schema = @Schema(implementation = ErrorResponse.class)
            )
    )
    @ApiResponse(
            responseCode = "500",
            description = "프로필 이미지 읽기, 저장 또는 삭제 실패 등 서버 내부 오류",
            content = @Content(
                    mediaType = "application/json",
                    schema = @Schema(implementation = ErrorResponse.class)
            )
    )
    @PatchMapping(
            value = "/{id}",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    ResponseEntity<EmployeeResponseDto> updateEmployee(
            @PathVariable Long id,

            @RequestPart("employee")
            @Valid EmployeeUpdateRequestDto employeeUpdateRequestDto,

            @RequestPart(value = "profileImage", required = false)
            MultipartFile profileImage,

            HttpServletRequest request
    );



    @Operation(summary = "직원 삭제")
    @ApiResponse(
            responseCode = "204",
            description = "직원 삭제 성공",
            content = @Content
    )
    @ApiResponse(
            responseCode = "400",
            description = "잘못된 직원 또는 프로필 이미지 삭제 요청",
            content = @Content(
                    mediaType = "application/json",
                    schema = @Schema(implementation = ErrorResponse.class)
            )
    )
    @ApiResponse(
            responseCode = "404",
            description = "직원 또는 프로필 이미지 정보를 찾을 수 없음",
            content = @Content(
                    mediaType = "application/json",
                    schema = @Schema(implementation = ErrorResponse.class)
            )
    )
    @ApiResponse(
            responseCode = "500",
            description = "프로필 이미지 삭제 실패 등 서버 내부 오류",
            content = @Content(
                    mediaType = "application/json",
                    schema = @Schema(implementation = ErrorResponse.class)
            )
    )
    @DeleteMapping("/{id}")
    ResponseEntity<Void> deleteEmployee(
            @PathVariable Long id,

            @RequestParam(required = false)
            String memo,

            HttpServletRequest request
    );
}
