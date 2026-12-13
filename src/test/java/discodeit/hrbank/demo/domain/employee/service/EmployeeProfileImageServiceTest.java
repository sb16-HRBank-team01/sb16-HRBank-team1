package discodeit.hrbank.demo.domain.employee.service;

import org.springframework.context.ApplicationEventPublisher;

import discodeit.hrbank.demo.domain.department.entity.Department;
import discodeit.hrbank.demo.domain.department.repository.DepartmentRepository;
import discodeit.hrbank.demo.domain.employee.dto.EmployeeCreateRequestDto;
import discodeit.hrbank.demo.domain.employee.mapper.EmployeeMapper;
import discodeit.hrbank.demo.domain.employee.repository.EmployeeRepository;
import discodeit.hrbank.demo.domain.file.dto.FileSaveRequestDto;
import discodeit.hrbank.demo.domain.file.dto.FileSaveResponseDto;
import discodeit.hrbank.demo.domain.file.repository.BinaryContentRepository;
import discodeit.hrbank.demo.domain.file.service.FileService;
import discodeit.hrbank.demo.domain.history.mapper.HistoryMapper;
import discodeit.hrbank.demo.domain.history.service.HistoryService;
import discodeit.hrbank.demo.global.exception.BusinessLogicException;
import discodeit.hrbank.demo.global.exception.ExceptionCode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class EmployeeProfileImageServiceTest {

    @Test
    @DisplayName("프로필 이미지 메타데이터 조회 실패 시 공통 예외가 발생한다")
    void profileImageMetadataNotFound() {
        // Given
        EmployeeRepository employeeRepository =
                mock(EmployeeRepository.class);

        DepartmentRepository departmentRepository =
                mock(DepartmentRepository.class);

        EmployeeMapper employeeMapper =
                mock(EmployeeMapper.class);

        FileService fileService =
                mock(FileService.class);

        BinaryContentRepository binaryContentRepository =
                mock(BinaryContentRepository.class);

        HistoryService historyService =
                mock(HistoryService.class);

        HistoryMapper historyMapper =
                mock(HistoryMapper.class);

        EmployeeService employeeService =
                new EmployeeService(
                        employeeRepository,
                        departmentRepository,
                        employeeMapper,
                        fileService,
                        binaryContentRepository,
                        historyService,
                        historyMapper,
                        mock(ApplicationEventPublisher.class)
                );

        Department department = mock(Department.class);

        EmployeeCreateRequestDto employeeRequest =
                new EmployeeCreateRequestDto(
                        "테스트직원",
                        "test@example.com",
                        1L,
                        "개발자",
                        LocalDate.of(2026, 1, 1),
                        "프로필 이미지 테스트"
                );

        FileSaveRequestDto imageRequest =
                new FileSaveRequestDto(
                        "profile.png",
                        "image/png",
                        new byte[]{1, 2, 3, 4}
                );

        FileSaveResponseDto savedFile =
                new FileSaveResponseDto(
                        999L,
                        "profile.png",
                        "image/png",
                        4L,
                        Instant.now()
                );

        when(departmentRepository.findById(1L))
                .thenReturn(Optional.of(department));

        when(employeeRepository.findByEmail(
                employeeRequest.email()
        )).thenReturn(Optional.empty());

        when(fileService.save(imageRequest))
                .thenReturn(savedFile);

        when(binaryContentRepository.findById(999L))
                .thenReturn(Optional.empty());

        // When & Then
        assertThatThrownBy(() ->
                employeeService.create(
                        employeeRequest,
                        imageRequest,
                        "127.0.0.1"
                )
        ).isInstanceOfSatisfying(
                BusinessLogicException.class,
                exception -> {
                    assertThat(exception.getExceptionCode())
                            .isEqualTo(ExceptionCode.FILE_NOT_FOUND);

                    assertThat(exception.getDetails())
                            .isEqualTo("fileId: 999");
                }
        ).hasMessage("파일을 찾을 수 없습니다.");

        verify(fileService).save(imageRequest);
        verify(binaryContentRepository).findById(999L);

        verify(employeeRepository, never())
                .saveAndFlush(any());

        verifyNoInteractions(
                employeeMapper,
                historyService,
                historyMapper
        );
    }
}
