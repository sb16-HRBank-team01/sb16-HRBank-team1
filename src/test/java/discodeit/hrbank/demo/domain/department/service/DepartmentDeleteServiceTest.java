package discodeit.hrbank.demo.domain.department.service;

import discodeit.hrbank.demo.domain.department.entity.Department;
import discodeit.hrbank.demo.domain.department.mapper.DepartmentMapper;
import discodeit.hrbank.demo.domain.department.repository.DepartmentRepository;
import discodeit.hrbank.demo.global.exception.BusinessLogicException;
import discodeit.hrbank.demo.global.exception.ExceptionCode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DepartmentDeleteServiceTest {

    @Mock
    private DepartmentRepository departmentRepository;

    @Mock
    private DepartmentMapper departmentMapper;

    @InjectMocks
    private DepartmentService departmentService;

    @Test
    @DisplayName("소속 직원이 없는 부서는 삭제할 수 있다")
    void deleteDepartmentSuccess() {
        // Given: 소속 직원이 없는 부서
        Long id = 1L;

        Department department = new Department(
                "개발팀",
                "개발 업무 담당",
                LocalDate.of(2026, 12, 10)
        );

        when(departmentRepository.findById(id))
                .thenReturn(Optional.of(department));

        when(departmentRepository.countEmployeesByDepartmentId(id))
                .thenReturn(0L);

        // When: 부서 삭제 요청
        departmentService.delete(id);

        // Then: 부서 삭제 메서드 호출 확인
        verify(departmentRepository).findById(id);
        verify(departmentRepository).countEmployeesByDepartmentId(id);
        verify(departmentRepository).delete(department);
    }

    @Test
    @DisplayName("소속 직원이 있는 부서는 삭제할 수 없다")
    void deleteDepartmentWithEmployees() {
        // Given: 소속 직원이 존재하는 부서
        Long id = 1L;

        Department department = new Department(
                "개발팀",
                "개발 업무 담당",
                LocalDate.of(2026, 12, 10)
        );

        when(departmentRepository.findById(id))
                .thenReturn(Optional.of(department));

        when(departmentRepository.countEmployeesByDepartmentId(id))
                .thenReturn(1L);

        // When: 부서 삭제 요청
        BusinessLogicException exception = assertThrows(
                BusinessLogicException.class,
                () -> departmentService.delete(id)
        );

        // Then: 예외 코드, 메시지 및 삭제 방지 확인
        assertEquals(
                ExceptionCode.DEPARTMENT_HAS_EMPLOYEES,
                exception.getExceptionCode()
        );

        assertEquals(
                "소속 직원이 존재하는 부서는 삭제할 수 없습니다.",
                exception.getMessage()
        );

        verify(departmentRepository).findById(id);
        verify(departmentRepository).countEmployeesByDepartmentId(id);
        verify(departmentRepository, never()).delete(any(Department.class));
    }

    @Test
    @DisplayName("존재하지 않는 부서를 삭제하면 예외가 발생한다")
    void deleteDepartmentNotFound() {
        // Given: 존재하지 않는 부서 ID
        Long id = 999L;

        when(departmentRepository.findById(id))
                .thenReturn(Optional.empty());

        // When: 존재하지 않는 부서 삭제 요청
        BusinessLogicException exception = assertThrows(
                BusinessLogicException.class,
                () -> departmentService.delete(id)
        );

        // Then: 예외 코드, 메시지 및 불필요한 호출 방지 확인
        assertEquals(
                ExceptionCode.DEPARTMENT_NOT_FOUND,
                exception.getExceptionCode()
        );

        assertEquals(
                "존재하지 않는 부서입니다.",
                exception.getMessage()
        );

        verify(departmentRepository).findById(id);
        verify(departmentRepository, never())
                .countEmployeesByDepartmentId(anyLong());

        verify(departmentRepository, never()).delete(any(Department.class));
    }
}