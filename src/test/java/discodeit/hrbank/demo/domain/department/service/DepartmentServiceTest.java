package discodeit.hrbank.demo.domain.department.service;

import discodeit.hrbank.demo.domain.department.dto.DepartmentCreateRequestDto;
import discodeit.hrbank.demo.domain.department.dto.DepartmentResponseDto;
import discodeit.hrbank.demo.domain.department.entity.Department;
import discodeit.hrbank.demo.domain.department.mapper.DepartmentMapper;
import discodeit.hrbank.demo.domain.department.repository.DepartmentRepository;
import discodeit.hrbank.demo.global.exception.BusinessLogicException;
import discodeit.hrbank.demo.global.exception.ExceptionCode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DepartmentServiceTest {

    private final LocalDate establishedDate =
            LocalDate.of(2026, 12, 9);
    @Mock
    private DepartmentRepository departmentRepository;
    @Mock
    private DepartmentMapper departmentMapper;
    @InjectMocks
    private DepartmentService departmentService;

    @Test
    void createDepartment() {
        DepartmentCreateRequestDto request =
                new DepartmentCreateRequestDto(
                        "개발팀",
                        "서비스 개발 담당",
                        establishedDate
                );

        Department department = new Department(
                request.name(),
                request.description(),
                request.establishedDate()
        );

        DepartmentResponseDto response =
                new DepartmentResponseDto(
                        1L,
                        request.name(),
                        request.description(),
                        request.establishedDate(),
                        0L
                );

        when(departmentRepository.existsByName("개발팀"))
                .thenReturn(false);

        when(departmentRepository.save(any(Department.class)))
                .thenReturn(department);

        when(departmentMapper.toDto(department, 0L))
                .thenReturn(response);

        DepartmentResponseDto result =
                departmentService.create(request);

        assertThat(result.id()).isEqualTo(1L);
        assertThat(result.name()).isEqualTo("개발팀");
        assertThat(result.description())
                .isEqualTo("서비스 개발 담당");
        assertThat(result.establishedDate())
                .isEqualTo(establishedDate);
        assertThat(result.employeeCount()).isZero();

        verify(departmentRepository).save(any(Department.class));
        verify(departmentMapper).toDto(department, 0L);
    }

    @Test
    void createDuplicateDepartment() {
        DepartmentCreateRequestDto request =
                new DepartmentCreateRequestDto(
                        "개발팀",
                        "서비스 개발 담당",
                        establishedDate
                );

        when(departmentRepository.existsByName("개발팀"))
                .thenReturn(true);

        assertThatThrownBy(() -> departmentService.create(request))
                .isInstanceOfSatisfying(
                        BusinessLogicException.class,
                        exception -> assertThat(exception.getExceptionCode())
                                .isEqualTo(ExceptionCode.DEPARTMENT_NAME_DUPLICATED)
                )
                .hasMessage("이미 존재하는 부서명입니다.");

        verify(departmentRepository, never())
                .save(any(Department.class));
    }

    @Test
    void createDepartmentWithoutName() {
        DepartmentCreateRequestDto request =
                new DepartmentCreateRequestDto(
                        null,
                        "부서 설명",
                        establishedDate
                );

        assertThatThrownBy(() -> departmentService.create(request))
                .isInstanceOfSatisfying(
                        BusinessLogicException.class,
                        exception -> assertThat(exception.getExceptionCode())
                                .isEqualTo(ExceptionCode.DEPARTMENT_NAME_REQUIRED)
                )
                .hasMessage("부서명은 필수입니다.");

        verifyNoInteractions(departmentRepository, departmentMapper);
    }

    @Test
    void createDepartmentWithBlankName() {
        DepartmentCreateRequestDto request =
                new DepartmentCreateRequestDto(
                        " ",
                        "부서 설명",
                        establishedDate
                );

        assertThatThrownBy(() -> departmentService.create(request))
                .isInstanceOfSatisfying(
                        BusinessLogicException.class,
                        exception -> assertThat(exception.getExceptionCode())
                                .isEqualTo(ExceptionCode.DEPARTMENT_NAME_REQUIRED)
                )
                .hasMessage("부서명은 필수입니다.");

        verifyNoInteractions(departmentRepository, departmentMapper);
    }

    @Test
    void createDepartmentWithLongName() {
        DepartmentCreateRequestDto request =
                new DepartmentCreateRequestDto(
                        "a".repeat(101),
                        "부서 설명",
                        establishedDate
                );

        assertThatThrownBy(() -> departmentService.create(request))
                .isInstanceOfSatisfying(
                        BusinessLogicException.class,
                        exception -> assertThat(exception.getExceptionCode())
                                .isEqualTo(ExceptionCode.DEPARTMENT_NAME_TOO_LONG)
                )
                .hasMessage("부서명은 100자 이하여야 합니다.");

        verifyNoInteractions(departmentRepository, departmentMapper);
    }

    @Test
    void createDepartmentWithLongDescription() {
        DepartmentCreateRequestDto request =
                new DepartmentCreateRequestDto(
                        "개발팀",
                        "a".repeat(256),
                        establishedDate
                );

        assertThatThrownBy(() -> departmentService.create(request))
                .isInstanceOfSatisfying(
                        BusinessLogicException.class,
                        exception -> assertThat(exception.getExceptionCode())
                                .isEqualTo(ExceptionCode.DEPARTMENT_DESCRIPTION_TOO_LONG)
                )
                .hasMessage("부서 설명은 255자 이하여야 합니다.");

        verifyNoInteractions(departmentRepository, departmentMapper);
    }

    @Test
    void createDepartmentWithoutEstablishedDate() {
        DepartmentCreateRequestDto request =
                new DepartmentCreateRequestDto(
                        "개발팀",
                        "부서 설명",
                        null
                );

        assertThatThrownBy(() -> departmentService.create(request))
                .isInstanceOfSatisfying(
                        BusinessLogicException.class,
                        exception -> assertThat(exception.getExceptionCode())
                                .isEqualTo(ExceptionCode.DEPARTMENT_ESTABLISHED_DATE_REQUIRED)
                )
                .hasMessage("설립일은 필수입니다.");

        verifyNoInteractions(departmentRepository, departmentMapper);
    }
}