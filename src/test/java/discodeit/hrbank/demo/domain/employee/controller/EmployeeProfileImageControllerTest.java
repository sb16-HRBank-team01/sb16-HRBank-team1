package discodeit.hrbank.demo.domain.employee.controller;

import discodeit.hrbank.demo.domain.employee.dto.EmployeeCreateRequestDto;
import discodeit.hrbank.demo.domain.employee.dto.EmployeeUpdateRequestDto;
import discodeit.hrbank.demo.domain.employee.service.EmployeeService;
import discodeit.hrbank.demo.global.exception.BusinessLogicException;
import discodeit.hrbank.demo.global.exception.ExceptionCode;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class EmployeeProfileImageControllerTest {

    private EmployeeService employeeService;
    private EmployeeController employeeController;
    private MultipartFile profileImage;
    private HttpServletRequest request;

    @BeforeEach
    void setUp() throws IOException {
        employeeService = mock(EmployeeService.class);
        employeeController = new EmployeeController(employeeService);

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
                        exception -> org.assertj.core.api.Assertions
                                .assertThat(exception.getExceptionCode())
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
                        exception -> org.assertj.core.api.Assertions
                                .assertThat(exception.getExceptionCode())
                                .isEqualTo(ExceptionCode.PROFILE_IMAGE_READ_FAILED)
                ).hasMessage("Failed to read profile image.")
                .hasCauseInstanceOf(IOException.class);

        verifyNoInteractions(employeeService);
    }
}