package discodeit.hrbank.demo.domain.department.controller;

import discodeit.hrbank.demo.domain.department.dto.DepartmentResponseDto;
import discodeit.hrbank.demo.domain.department.service.DepartmentService;
import discodeit.hrbank.demo.domain.global.dto.CursorPageResponseDto;
import discodeit.hrbank.demo.global.exception.BusinessLogicException;
import discodeit.hrbank.demo.global.exception.ExceptionCode;
import discodeit.hrbank.demo.global.exception.GlobalExceptionHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDate;
import java.util.List;

import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class DepartmentListControllerTest {

    @Mock
    private DepartmentService departmentService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .standaloneSetup(
                        new DepartmentController(departmentService)
                )
                .setControllerAdvice(
                        new GlobalExceptionHandler()
                )
                .build();
    }

    @Test
    @DisplayName("부서 목록 정상 조회")
    void findAllSuccess() throws Exception {
        // Given
        DepartmentResponseDto department =
                new DepartmentResponseDto(
                        1L,
                        "개발팀",
                        "서비스 개발",
                        LocalDate.of(2026, 1, 1),
                        3L
                );

        CursorPageResponseDto<DepartmentResponseDto> response =
                new CursorPageResponseDto<>(
                        List.of(department),
                        null,
                        null,
                        10,
                        1L,
                        false
                );

        given(departmentService.findAll(
                null, null, null, null, null, null
        )).willReturn(response);

        // When & Then
        mockMvc.perform(get("/api/departments"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(1))
                .andExpect(jsonPath("$.content[0].name").value("개발팀"))
                .andExpect(jsonPath("$.content[0].employeeCount").value(3))
                .andExpect(jsonPath("$.size").value(10))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.hasNext").value(false));
    }

    @Test
    @DisplayName("잘못된 정렬 필드 요청")
    void invalidSortField() throws Exception {
        // Given
        given(departmentService.findAll(
                null, "invalid", null, null, null, null
        )).willThrow(new BusinessLogicException(
                ExceptionCode.DEPARTMENT_INVALID_SORT_FIELD
        ));

        // When & Then
        mockMvc.perform(get("/api/departments")
                        .param("sortField", "invalid"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message")
                        .value("지원하지 않는 정렬 필드입니다."))
                .andExpect(jsonPath("$.details").doesNotExist());
    }

    @Test
    @DisplayName("잘못된 정렬 방향 요청")
    void invalidSortDirection() throws Exception {
        // Given
        given(departmentService.findAll(
                null, null, "invalid", null, null, null
        )).willThrow(new BusinessLogicException(
                ExceptionCode.DEPARTMENT_INVALID_SORT_DIRECTION
        ));

        // When & Then
        mockMvc.perform(get("/api/departments")
                        .param("sortDirection", "invalid"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message")
                        .value("지원하지 않는 정렬 방향입니다."))
                .andExpect(jsonPath("$.details").doesNotExist());
    }

    @Test
    @DisplayName("잘못된 날짜 cursor 요청")
    void invalidDateCursor() throws Exception {
        // Given
        given(departmentService.findAll(
                null, "establishedDate", null, "abc", 1L, null
        )).willThrow(new BusinessLogicException(
                ExceptionCode.DEPARTMENT_INVALID_DATE_CURSOR
        ));

        // When & Then
        mockMvc.perform(get("/api/departments")
                        .param("sortField", "establishedDate")
                        .param("cursor", "abc")
                        .param("idAfter", "1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message")
                        .value("설립일 cursor는 yyyy-MM-dd 형식이어야 합니다."))
                .andExpect(jsonPath("$.details").doesNotExist());
    }

    @Test
    @DisplayName("cursor만 전달한 요청")
    void missingIdAfter() throws Exception {
        // Given
        given(departmentService.findAll(
                null, null, null, "2026-01-01", null, null
        )).willThrow(new BusinessLogicException(
                ExceptionCode.DEPARTMENT_INVALID_CURSOR_PAIR
        ));

        // When & Then
        mockMvc.perform(get("/api/departments")
                        .param("cursor", "2026-01-01"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message")
                        .value("cursor와 idAfter는 함께 전달해야 합니다."))
                .andExpect(jsonPath("$.details").doesNotExist());
    }

    @Test
    @DisplayName("페이지 크기가 0인 요청")
    void invalidMinimumSize() throws Exception {
        // Given
        given(departmentService.findAll(
                null, null, null, null, null, 0
        )).willThrow(new BusinessLogicException(
                ExceptionCode.DEPARTMENT_INVALID_PAGE_SIZE
        ));

        // When & Then
        mockMvc.perform(get("/api/departments")
                        .param("size", "0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message")
                        .value("페이지 크기는 1 이상 100 이하여야 합니다."))
                .andExpect(jsonPath("$.details").doesNotExist());
    }

    @Test
    @DisplayName("페이지 크기가 100을 초과하는 요청")
    void invalidMaximumSize() throws Exception {
        // Given
        given(departmentService.findAll(
                null, null, null, null, null, 101
        )).willThrow(new BusinessLogicException(
                ExceptionCode.DEPARTMENT_INVALID_PAGE_SIZE
        ));

        // When & Then
        mockMvc.perform(get("/api/departments")
                        .param("size", "101"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message")
                        .value("페이지 크기는 1 이상 100 이하여야 합니다."))
                .andExpect(jsonPath("$.details").doesNotExist());
    }

    @Test
    @DisplayName("음수 idAfter 요청")
    void invalidNegativeIdAfter() throws Exception {
        // Given
        given(departmentService.findAll(
                null, null, null, "2026-01-01", -1L, null
        )).willThrow(new BusinessLogicException(
                ExceptionCode.DEPARTMENT_INVALID_ID_AFTER
        ));

        // When & Then
        mockMvc.perform(get("/api/departments")
                        .param("cursor", "2026-01-01")
                        .param("idAfter", "-1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message")
                        .value("idAfter는 양수여야 합니다."))
                .andExpect(jsonPath("$.details").doesNotExist());
    }

    @Test
    @DisplayName("숫자가 아닌 size 요청")
    void invalidSizeType() throws Exception {
        // Given
        String invalidSize = "abc";

        // When & Then
        mockMvc.perform(get("/api/departments")
                        .param("size", invalidSize))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message")
                        .value("요청 파라미터 형식이 올바르지 않습니다."))
                .andExpect(jsonPath("$.details").value("size"));

        verifyNoInteractions(departmentService);
    }

    @Test
    @DisplayName("숫자가 아닌 idAfter 요청")
    void invalidIdAfterType() throws Exception {
        // Given
        String invalidIdAfter = "abc";

        // When & Then
        mockMvc.perform(get("/api/departments")
                        .param("idAfter", invalidIdAfter))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message")
                        .value("요청 파라미터 형식이 올바르지 않습니다."))
                .andExpect(jsonPath("$.details").value("idAfter"));

        verifyNoInteractions(departmentService);
    }
}