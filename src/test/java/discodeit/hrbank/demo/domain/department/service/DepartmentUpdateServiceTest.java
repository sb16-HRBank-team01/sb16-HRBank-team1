package discodeit.hrbank.demo.domain.department.service;

import discodeit.hrbank.demo.domain.department.dto.DepartmentResponseDto;
import discodeit.hrbank.demo.domain.department.dto.DepartmentUpdateRequestDto;
import discodeit.hrbank.demo.domain.department.entity.Department;
import discodeit.hrbank.demo.domain.department.mapper.DepartmentMapper;
import discodeit.hrbank.demo.domain.department.repository.DepartmentRepository;
import discodeit.hrbank.demo.global.exception.BusinessLogicException;
import discodeit.hrbank.demo.global.exception.ExceptionCode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DepartmentUpdateServiceTest {

    private final Long departmentId = 1L;
    private final LocalDate establishedDate =
            LocalDate.of(2026, 12, 9);
    @Mock
    private DepartmentRepository departmentRepository;
    @Mock
    private DepartmentMapper departmentMapper;
    @InjectMocks
    private DepartmentService departmentService;
    private Department department;

    @BeforeEach
    void setUp() {
        department = new Department(
                "개발팀",
                "서비스 개발 담당",
                establishedDate
        );
    }

    @Test
    void updateDepartment() {
        LocalDate newDate = LocalDate.of(2026, 12, 10);

        DepartmentUpdateRequestDto request =
                new DepartmentUpdateRequestDto(
                        "기술팀",
                        "기술 관리 담당",
                        newDate,
                        true,
                        true,
                        true
                );

        when(departmentRepository.findById(departmentId))
                .thenReturn(Optional.of(department));

        departmentService.update(departmentId, request);

        assertThat(department.getName()).isEqualTo("기술팀");
        assertThat(department.getDescription())
                .isEqualTo("기술 관리 담당");
        assertThat(department.getEstablishedDate())
                .isEqualTo(newDate);
    }

    @Test
    void updateDepartmentPartially() {
        DepartmentUpdateRequestDto request =
                new DepartmentUpdateRequestDto(
                        "기술팀", null, null,
                        true, false, false
                );

        when(departmentRepository.findById(departmentId))
                .thenReturn(Optional.of(department));

        departmentService.update(departmentId, request);

        assertThat(department.getName()).isEqualTo("기술팀");
        assertThat(department.getDescription())
                .isEqualTo("서비스 개발 담당");
        assertThat(department.getEstablishedDate())
                .isEqualTo(establishedDate);
    }

    @Test
    void updateDepartmentDescriptionToNull() {
        DepartmentUpdateRequestDto request =
                new DepartmentUpdateRequestDto(
                        null, null, null,
                        false, true, false
                );

        when(departmentRepository.findById(departmentId))
                .thenReturn(Optional.of(department));

        departmentService.update(departmentId, request);

        assertThat(department.getDescription()).isNull();
        assertThat(department.getName()).isEqualTo("개발팀");
    }

    @Test
    void updateDepartmentNameToNull() {
        DepartmentUpdateRequestDto request =
                new DepartmentUpdateRequestDto(
                        null, null, null,
                        true, false, false
                );

        when(departmentRepository.findById(departmentId))
                .thenReturn(Optional.of(department));

        assertThatThrownBy(() ->
                departmentService.update(departmentId, request))
                .isInstanceOfSatisfying(
                        BusinessLogicException.class,
                        exception -> assertThat(exception.getExceptionCode())
                                .isEqualTo(ExceptionCode.DEPARTMENT_NAME_REQUIRED)
                )
                .hasMessage("부서명은 필수입니다.");
    }

    @Test
    void updateDepartmentEstablishedDateToNull() {
        DepartmentUpdateRequestDto request =
                new DepartmentUpdateRequestDto(
                        null, null, null,
                        false, false, true
                );

        when(departmentRepository.findById(departmentId))
                .thenReturn(Optional.of(department));

        assertThatThrownBy(() ->
                departmentService.update(departmentId, request))
                .isInstanceOfSatisfying(
                        BusinessLogicException.class,
                        exception -> assertThat(exception.getExceptionCode())
                                .isEqualTo(ExceptionCode.DEPARTMENT_ESTABLISHED_DATE_REQUIRED)
                )
                .hasMessage("설립일은 필수입니다.");
    }

    @Test
    void updateDuplicateDepartmentName() {
        DepartmentUpdateRequestDto request =
                new DepartmentUpdateRequestDto(
                        "인사팀", null, null,
                        true, false, false
                );

        when(departmentRepository.findById(departmentId))
                .thenReturn(Optional.of(department));

        when(departmentRepository.existsByNameAndIdNot(
                "인사팀", departmentId))
                .thenReturn(true);

        assertThatThrownBy(() ->
                departmentService.update(departmentId, request))
                .isInstanceOfSatisfying(
                        BusinessLogicException.class,
                        exception -> assertThat(exception.getExceptionCode())
                                .isEqualTo(ExceptionCode.DEPARTMENT_NAME_DUPLICATED)
                )
                .hasMessage("이미 존재하는 부서명입니다.");
    }

    @Test
    void updateDepartmentWithSameName() {
        DepartmentUpdateRequestDto request =
                new DepartmentUpdateRequestDto(
                        "개발팀", null, null,
                        true, false, false
                );

        when(departmentRepository.findById(departmentId))
                .thenReturn(Optional.of(department));

        assertThatCode(() ->
                departmentService.update(departmentId, request))
                .doesNotThrowAnyException();

        verify(departmentRepository)
                .existsByNameAndIdNot("개발팀", departmentId);
    }

    @Test
    void updateDepartmentWithBlankName() {
        DepartmentUpdateRequestDto request =
                new DepartmentUpdateRequestDto(
                        " ", null, null,
                        true, false, false
                );

        when(departmentRepository.findById(departmentId))
                .thenReturn(Optional.of(department));

        assertThatThrownBy(() ->
                departmentService.update(departmentId, request))
                .isInstanceOfSatisfying(
                        BusinessLogicException.class,
                        exception -> assertThat(exception.getExceptionCode())
                                .isEqualTo(ExceptionCode.DEPARTMENT_NAME_REQUIRED)
                )
                .hasMessage("부서명은 필수입니다.");
    }

    @Test
    void updateDepartmentWithLongName() {
        DepartmentUpdateRequestDto request =
                new DepartmentUpdateRequestDto(
                        "a".repeat(101), null, null,
                        true, false, false
                );

        when(departmentRepository.findById(departmentId))
                .thenReturn(Optional.of(department));

        assertThatThrownBy(() ->
                departmentService.update(departmentId, request))
                .isInstanceOfSatisfying(
                        BusinessLogicException.class,
                        exception -> assertThat(exception.getExceptionCode())
                                .isEqualTo(ExceptionCode.DEPARTMENT_NAME_TOO_LONG)
                )
                .hasMessage("부서명은 100자 이하여야 합니다.");
    }

    @Test
    void updateDepartmentWithLongDescription() {
        DepartmentUpdateRequestDto request =
                new DepartmentUpdateRequestDto(
                        null, "a".repeat(256), null,
                        false, true, false
                );

        when(departmentRepository.findById(departmentId))
                .thenReturn(Optional.of(department));

        assertThatThrownBy(() ->
                departmentService.update(departmentId, request))
                .isInstanceOfSatisfying(
                        BusinessLogicException.class,
                        exception -> assertThat(exception.getExceptionCode())
                                .isEqualTo(ExceptionCode.DEPARTMENT_DESCRIPTION_TOO_LONG)
                )
                .hasMessage("부서 설명은 255자 이하여야 합니다.");
    }

    @Test
    void updateNonexistentDepartment() {
        DepartmentUpdateRequestDto request =
                new DepartmentUpdateRequestDto(
                        null, null, null,
                        false, false, false
                );

        when(departmentRepository.findById(departmentId))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() ->
                departmentService.update(departmentId, request))
                .isInstanceOfSatisfying(
                        BusinessLogicException.class,
                        exception -> assertThat(exception.getExceptionCode())
                                .isEqualTo(ExceptionCode.DEPARTMENT_NOT_FOUND)
                )
                .hasMessage("존재하지 않는 부서입니다.");
    }

    @Test
    void updateDepartmentWithEmployeeCount() {
        DepartmentUpdateRequestDto request =
                new DepartmentUpdateRequestDto(
                        "기술팀", null, null,
                        true, false, false
                );

        DepartmentResponseDto response =
                new DepartmentResponseDto(
                        departmentId,
                        "기술팀",
                        "서비스 개발 담당",
                        establishedDate,
                        5L
                );

        when(departmentRepository.findById(departmentId))
                .thenReturn(Optional.of(department));

        when(departmentRepository
                .countEmployeesByDepartmentId(departmentId))
                .thenReturn(5L);

        when(departmentMapper.toDto(department, 5L))
                .thenReturn(response);

        DepartmentResponseDto result =
                departmentService.update(departmentId, request);

        assertThat(result.name()).isEqualTo("기술팀");
        assertThat(result.employeeCount()).isEqualTo(5L);

        verify(departmentRepository)
                .countEmployeesByDepartmentId(departmentId);

        verify(departmentMapper).toDto(department, 5L);
    }
}