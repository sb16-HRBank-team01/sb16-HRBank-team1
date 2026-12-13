package discodeit.hrbank.demo.domain.department.controller;

import discodeit.hrbank.demo.domain.department.service.DepartmentService;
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

import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class DepartmentDeleteControllerTest {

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
    @DisplayName("소속 직원이 없는 부서 삭제 시 204를 반환한다")
    void deleteDepartmentSuccess() throws Exception {
        // Given: 삭제 가능한 부서 ID
        Long id = 1L;

        // When: 부서 삭제 API 요청
        var result = mockMvc.perform(
                delete("/api/departments/{id}", id)
        );

        // Then: 삭제 성공 및 빈 응답 본문 확인
        result.andExpect(status().isNoContent())
                .andExpect(content().string(""));

        verify(departmentService).delete(id);
    }

    @Test
    @DisplayName("소속 직원이 있는 부서 삭제 시 400을 반환한다")
    void deleteDepartmentWithEmployees() throws Exception {
        // Given: 소속 직원이 존재하는 부서
        Long id = 1L;

        doThrow(new BusinessLogicException(
                ExceptionCode.DEPARTMENT_HAS_EMPLOYEES
        )).when(departmentService).delete(id);

        // When: 부서 삭제 API 요청
        var result = mockMvc.perform(
                delete("/api/departments/{id}", id)
        );

        // Then: 공통 예외 응답 및 삭제 제한 확인
        result.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value(
                        "소속 직원이 존재하는 부서는 삭제할 수 없습니다."
                ))
                .andExpect(jsonPath("$.details").doesNotExist());

        verify(departmentService).delete(id);
    }

    @Test
    @DisplayName("존재하지 않는 부서 삭제 시 404를 반환한다")
    void deleteDepartmentNotFound() throws Exception {
        // Given: 존재하지 않는 부서 ID
        Long id = 999L;

        doThrow(new BusinessLogicException(
                ExceptionCode.DEPARTMENT_NOT_FOUND
        )).when(departmentService).delete(id);

        // When: 존재하지 않는 부서 삭제 요청
        var result = mockMvc.perform(
                delete("/api/departments/{id}", id)
        );

        // Then: 공통 예외 응답 및 부서 미존재 확인
        result.andExpect(status().isNotFound())
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value(
                        "존재하지 않는 부서입니다."
                ))
                .andExpect(jsonPath("$.details").doesNotExist());

        verify(departmentService).delete(id);
    }

    @Test
    @DisplayName("잘못된 부서 ID 형식으로 요청하면 400을 반환한다")
    void deleteDepartmentInvalidId() throws Exception {
        // Given: 숫자가 아닌 부서 ID
        String id = "abc";

        // When: 잘못된 ID로 삭제 요청
        var result = mockMvc.perform(
                delete("/api/departments/{id}", id)
        );

        // Then: 공통 예외 응답 및 잘못된 파라미터 확인
        result.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value(
                        "요청 파라미터 형식이 올바르지 않습니다."
                ))
                .andExpect(jsonPath("$.details").value("id"));

        verifyNoInteractions(departmentService);
    }
}