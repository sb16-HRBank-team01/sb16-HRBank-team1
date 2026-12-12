package discodeit.hrbank.demo.domain.employee.controller;

import discodeit.hrbank.demo.domain.employee.dto.EmployeeCreateRequestDto;
import discodeit.hrbank.demo.domain.employee.dto.EmployeeUpdateRequestDto;
import discodeit.hrbank.demo.domain.employee.service.EmployeeService;
import discodeit.hrbank.demo.global.exception.BusinessLogicException;
import discodeit.hrbank.demo.global.exception.ExceptionCode;
import discodeit.hrbank.demo.global.exception.GlobalExceptionHandler;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class EmployeeProfileImageControllerTest {

    private EmployeeService employeeService;
    private EmployeeController employeeController;
    private MultipartFile profileImage;
    private HttpServletRequest request;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() throws IOException {
        employeeService = mock(EmployeeService.class);
        employeeController = new EmployeeController(employeeService);

        mockMvc = MockMvcBuilders
                .standaloneSetup(employeeController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();

        profileImage = mock(MultipartFile.class);
        request = mock(HttpServletRequest.class);

        when(profileImage.isEmpty()).thenReturn(false);
        when(profileImage.getOriginalFilename()).thenReturn("profile.png");
        when(profileImage.getContentType()).thenReturn("image/png");
        when(profileImage.getBytes())
                .thenThrow(new IOException("Image read failed"));
    }

    @Test
    @DisplayName("직원 등록 시 프로필 이미지 읽기 실패를 공통 예외로 처리한다")
    void createEmployeeProfileImageReadFailure() {
        // Given
        EmployeeCreateRequestDto employeeRequest =
                mock(EmployeeCreateRequestDto.class);

        // When & Then
        assertThatThrownBy(() ->
                employeeController.createEmployee(
                        employeeRequest,
                        profileImage,
                        request
                )
        ).isInstanceOfSatisfying(
                        BusinessLogicException.class,
                        exception -> assertThat(exception.getExceptionCode())
                                .isEqualTo(ExceptionCode.PROFILE_IMAGE_READ_FAILED)
                ).hasMessage("Failed to read profile image.")
                .hasCauseInstanceOf(IOException.class);

        verifyNoInteractions(employeeService);
    }

    @Test
    @DisplayName("직원 수정 시 프로필 이미지 읽기 실패를 공통 예외로 처리한다")
    void updateEmployeeProfileImageReadFailure() {
        // Given
        EmployeeUpdateRequestDto employeeRequest =
                mock(EmployeeUpdateRequestDto.class);

        // When & Then
        assertThatThrownBy(() ->
                employeeController.updateEmployee(
                        1L,
                        employeeRequest,
                        profileImage,
                        request
                )
        ).isInstanceOfSatisfying(
                        BusinessLogicException.class,
                        exception -> assertThat(exception.getExceptionCode())
                                .isEqualTo(ExceptionCode.PROFILE_IMAGE_READ_FAILED)
                ).hasMessage("Failed to read profile image.")
                .hasCauseInstanceOf(IOException.class);

        verifyNoInteractions(employeeService);
    }

    @Test
    @DisplayName("직원 등록 시 프로필 이미지 읽기 실패는 HTTP 500을 반환한다")
    void createEmployeeProfileImageReadFailureResponse() throws Exception {
        // Given
        String employeeJson = """
                {
                    "name": "테스트직원",
                    "email": "test94@example.com",
                    "departmentId": 1,
                    "position": "사원",
                    "hireDate": "2026-01-01"
                }
                """;

        MockMultipartFile employeePart = new MockMultipartFile(
                "employee",
                "",
                MediaType.APPLICATION_JSON_VALUE,
                employeeJson.getBytes(StandardCharsets.UTF_8)
        );

        // When & Then
        mockMvc.perform(
                        multipart("/api/employees")
                                .file(employeePart)
                                .file(createUnreadableProfileImage())
                )
                .andExpect(status().isInternalServerError())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.message")
                        .value("Failed to read profile image."))
                .andExpect(jsonPath("$.details").doesNotExist());

        verifyNoInteractions(employeeService);
    }

    @Test
    @DisplayName("직원 수정 시 프로필 이미지 읽기 실패는 HTTP 500을 반환한다")
    void updateEmployeeProfileImageReadFailureResponse() throws Exception {
        // Given
        String employeeJson = """
                {
                    "name": "수정테스트직원"
                }
                """;

        MockMultipartFile employeePart = new MockMultipartFile(
                "employee",
                "",
                MediaType.APPLICATION_JSON_VALUE,
                employeeJson.getBytes(StandardCharsets.UTF_8)
        );

        // When & Then
        mockMvc.perform(
                        multipart(HttpMethod.PATCH, "/api/employees/{id}", 1L)
                                .file(employeePart)
                                .file(createUnreadableProfileImage())
                )
                .andExpect(status().isInternalServerError())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.message")
                        .value("Failed to read profile image."))
                .andExpect(jsonPath("$.details").doesNotExist());

        verifyNoInteractions(employeeService);
    }

    @Test
    @DisplayName("직원 등록 시 이름이 비어 있으면 HTTP 400을 반환한다")
    void createEmployeeWithBlankName() throws Exception {
        // Given
        String employeeJson = """
                {
                    "name": "",
                    "email": "test94@example.com",
                    "departmentId": 1,
                    "position": "사원",
                    "hireDate": "2026-01-01"
                }
                """;

        // When & Then
        mockMvc.perform(
                        multipart("/api/employees")
                                .file(createEmployeePart(employeeJson))
                )
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message")
                        .value("잘못된 요청입니다."))
                .andExpect(jsonPath("$.details")
                        .value("name: Name is required."));

        verifyNoInteractions(employeeService);
    }

    @Test
    @DisplayName("직원 등록 시 이메일 형식이 잘못되면 HTTP 400을 반환한다")
    void createEmployeeWithInvalidEmail() throws Exception {
        // Given
        String employeeJson = """
                {
                    "name": "테스트직원",
                    "email": "invalid-email",
                    "departmentId": 1,
                    "position": "사원",
                    "hireDate": "2026-01-01"
                }
                """;

        // When & Then
        mockMvc.perform(
                        multipart("/api/employees")
                                .file(createEmployeePart(employeeJson))
                )
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message")
                        .value("잘못된 요청입니다."))
                .andExpect(jsonPath("$.details")
                        .value("email: Invalid email format."));

        verifyNoInteractions(employeeService);
    }

    @Test
    @DisplayName("직원 수정 시 이름이 비어 있으면 HTTP 400을 반환한다")
    void updateEmployeeWithBlankName() throws Exception {
        // Given
        String employeeJson = """
                {
                    "name": ""
                }
                """;

        // When & Then
        mockMvc.perform(
                        multipart(HttpMethod.PATCH, "/api/employees/{id}", 1L)
                                .file(createEmployeePart(employeeJson))
                )
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message")
                        .value("잘못된 요청입니다."))
                .andExpect(jsonPath("$.details")
                        .value("name: Name must not be blank."));

        verifyNoInteractions(employeeService);
    }

    @Test
    @DisplayName("직원 수정 시 부서 ID가 양수가 아니면 HTTP 400을 반환한다")
    void updateEmployeeWithInvalidDepartmentId() throws Exception {
        // Given
        String employeeJson = """
                {
                    "departmentId": 0
                }
                """;

        // When & Then
        mockMvc.perform(
                        multipart(HttpMethod.PATCH, "/api/employees/{id}", 1L)
                                .file(createEmployeePart(employeeJson))
                )
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message")
                        .value("잘못된 요청입니다."))
                .andExpect(jsonPath("$.details")
                        .value("departmentId: Department ID must be positive."));

        verifyNoInteractions(employeeService);
    }

    private MockMultipartFile createEmployeePart(String employeeJson) {
        return new MockMultipartFile(
                "employee",
                "",
                MediaType.APPLICATION_JSON_VALUE,
                employeeJson.getBytes(StandardCharsets.UTF_8)
        );
    }

    private MockMultipartFile createUnreadableProfileImage() {
        return new MockMultipartFile(
                "profileImage",
                "profile.png",
                MediaType.IMAGE_PNG_VALUE,
                new byte[]{1, 2, 3}
        ) {
            @Override
            public byte[] getBytes() throws IOException {
                throw new IOException("Image read failed");
            }
        };
    }
}