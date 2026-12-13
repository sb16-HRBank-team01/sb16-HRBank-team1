package discodeit.hrbank.demo.domain.department.service;

import discodeit.hrbank.demo.domain.department.dto.DepartmentResponseDto;
import discodeit.hrbank.demo.domain.department.entity.Department;
import discodeit.hrbank.demo.domain.department.mapper.DepartmentMapper;
import discodeit.hrbank.demo.domain.department.repository.DepartmentRepository;
import discodeit.hrbank.demo.domain.global.dto.CursorPageResponseDto;
import discodeit.hrbank.demo.global.exception.BusinessLogicException;
import discodeit.hrbank.demo.global.exception.ExceptionCode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageRequest;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.anyList;
import static org.mockito.Mockito.anyLong;
import static org.mockito.Mockito.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DepartmentListServiceTest {

    @Mock
    private DepartmentRepository departmentRepository;

    @Mock
    private DepartmentMapper departmentMapper;

    @InjectMocks
    private DepartmentService departmentService;

    private Department development;
    private Department humanResources;
    private Department finance;

    @BeforeEach
    void setUp() {
        development = createDepartment(
                1L, "개발팀", "소프트웨어 개발",
                LocalDate.of(2020, 1, 1)
        );

        humanResources = createDepartment(
                2L, "인사팀", "직원 관리",
                LocalDate.of(2020, 1, 1)
        );

        finance = createDepartment(
                3L, "재무팀", "재무 관리",
                LocalDate.of(2021, 1, 1)
        );
    }

    private Department createDepartment(
            Long id,
            String name,
            String description,
            LocalDate establishedDate
    ) {
        Department department = mock(Department.class);

        lenient().when(department.getId()).thenReturn(id);
        lenient().when(department.getName()).thenReturn(name);
        lenient().when(department.getDescription()).thenReturn(description);
        lenient().when(department.getEstablishedDate()).thenReturn(establishedDate);

        return department;
    }

    private void mockMapping(
            Department department,
            Long employeeCount
    ) {
        DepartmentResponseDto responseDto =
                new DepartmentResponseDto(
                        department.getId(),
                        department.getName(),
                        department.getDescription(),
                        department.getEstablishedDate(),
                        employeeCount
                );

        when(departmentMapper.toDto(department, employeeCount))
                .thenReturn(responseDto);
    }

    @Test
    void findAllWithDefaultConditions() {
        when(departmentRepository.findByEstablishedDateAsc(
                null, null, null, PageRequest.of(0, 11)
        )).thenReturn(List.of(development));

        when(departmentRepository.countByKeyword(null))
                .thenReturn(1L);

        mockMapping(development, 0L);

        CursorPageResponseDto<DepartmentResponseDto> result =
                departmentService.findAll(
                        null, null, null, null, null, null
                );

        assertEquals(1, result.content().size());
        assertEquals(10, result.size());
        assertEquals(1L, result.totalElements());
        assertFalse(result.hasNext());
        assertNull(result.nextCursor());
        assertNull(result.nextIdAfter());
    }

    @Test
    void applyMaximumPageSize() {
        when(departmentRepository.findByEstablishedDateAsc(
                null, null, null, PageRequest.of(0, 101)
        )).thenReturn(List.of());

        CursorPageResponseDto<DepartmentResponseDto> result =
                departmentService.findAll(
                        null, null, null, null, null, 100
                );

        assertEquals(100, result.size());

        verify(departmentRepository)
                .findByEstablishedDateAsc(
                        null, null, null, PageRequest.of(0, 101)
                );
    }

    @Test
    void searchByNameOrDescription() {
        when(departmentRepository.findByEstablishedDateAsc(
                "개발", null, null, PageRequest.of(0, 11)
        )).thenReturn(List.of(development));

        when(departmentRepository.countByKeyword("개발"))
                .thenReturn(1L);

        mockMapping(development, 0L);

        CursorPageResponseDto<DepartmentResponseDto> result =
                departmentService.findAll(
                        " 개발 ", null, null, null, null, null
                );

        assertEquals(1, result.content().size());
        assertEquals("개발팀", result.content().get(0).name());
        assertEquals(1L, result.totalElements());
    }

    @Test
    void searchWithBlankKeyword() {
        when(departmentRepository.findByEstablishedDateAsc(
                null, null, null, PageRequest.of(0, 11)
        )).thenReturn(List.of());

        departmentService.findAll(
                "   ", null, null, null, null, null
        );

        verify(departmentRepository)
                .findByEstablishedDateAsc(
                        null, null, null, PageRequest.of(0, 11)
                );
    }

    @Test
    void sortByNameAsc() {
        when(departmentRepository.findByNameAsc(
                null, null, null, PageRequest.of(0, 11)
        )).thenReturn(List.of());

        departmentService.findAll(
                null, "name", "ASC", null, null, 10
        );

        verify(departmentRepository).findByNameAsc(
                null, null, null, PageRequest.of(0, 11)
        );
    }

    @Test
    void sortByNameDesc() {
        when(departmentRepository.findByNameDesc(
                null, null, null, PageRequest.of(0, 11)
        )).thenReturn(List.of());

        departmentService.findAll(
                null, "name", "DESC", null, null, 10
        );

        verify(departmentRepository).findByNameDesc(
                null, null, null, PageRequest.of(0, 11)
        );
    }

    @Test
    void sortByEstablishedDateAsc() {
        when(departmentRepository.findByEstablishedDateAsc(
                null, null, null, PageRequest.of(0, 11)
        )).thenReturn(List.of());

        departmentService.findAll(
                null, "establishedDate", "ASC", null, null, 10
        );

        verify(departmentRepository).findByEstablishedDateAsc(
                null, null, null, PageRequest.of(0, 11)
        );
    }

    @Test
    void sortByEstablishedDateDesc() {
        when(departmentRepository.findByEstablishedDateDesc(
                null, null, null, PageRequest.of(0, 11)
        )).thenReturn(List.of());

        departmentService.findAll(
                null, "establishedDate", "DESC", null, null, 10
        );

        verify(departmentRepository).findByEstablishedDateDesc(
                null, null, null, PageRequest.of(0, 11)
        );
    }

    @Test
    void paginateWithNextPage() {
        when(departmentRepository.findByEstablishedDateAsc(
                null, null, null, PageRequest.of(0, 3)
        )).thenReturn(List.of(
                development, humanResources, finance
        ));

        when(departmentRepository.countByKeyword(null))
                .thenReturn(3L);

        mockMapping(development, 0L);
        mockMapping(humanResources, 0L);

        CursorPageResponseDto<DepartmentResponseDto> result =
                departmentService.findAll(
                        null, "establishedDate", "ASC",
                        null, null, 2
                );

        assertEquals(2, result.content().size());
        assertEquals(3L, result.totalElements());
        assertTrue(result.hasNext());
        assertEquals("2020-01-01", result.nextCursor());
        assertEquals(2L, result.nextIdAfter());

        verify(departmentRepository)
                .countEmployeesByDepartmentIds(List.of(1L, 2L));

        verify(departmentMapper, never())
                .toDto(eq(finance), anyLong());
    }

    @Test
    void paginateWithNameCursor() {
        when(departmentRepository.findByNameAsc(
                null, null, null, PageRequest.of(0, 2)
        )).thenReturn(List.of(development, humanResources));

        when(departmentRepository.countByKeyword(null))
                .thenReturn(2L);

        mockMapping(development, 0L);

        CursorPageResponseDto<DepartmentResponseDto> result =
                departmentService.findAll(
                        null, "name", "ASC", null, null, 1
                );

        assertTrue(result.hasNext());
        assertEquals("개발팀", result.nextCursor());
        assertEquals(1L, result.nextIdAfter());
    }

    @Test
    void findNextPageWithCursor() {
        when(departmentRepository.findByEstablishedDateAsc(
                null,
                LocalDate.of(2020, 1, 1),
                2L,
                PageRequest.of(0, 3)
        )).thenReturn(List.of(finance));

        when(departmentRepository.countByKeyword(null))
                .thenReturn(3L);

        mockMapping(finance, 0L);

        CursorPageResponseDto<DepartmentResponseDto> result =
                departmentService.findAll(
                        null, "establishedDate", "ASC",
                        "2020-01-01", 2L, 2
                );

        assertEquals(1, result.content().size());
        assertEquals(3L, result.content().get(0).id());
        assertEquals(3L, result.totalElements());
        assertFalse(result.hasNext());
        assertNull(result.nextCursor());
        assertNull(result.nextIdAfter());
    }

    @Test
    void findLastPage() {
        when(departmentRepository.findByEstablishedDateAsc(
                null, null, null, PageRequest.of(0, 3)
        )).thenReturn(List.of(development, humanResources));

        when(departmentRepository.countByKeyword(null))
                .thenReturn(2L);

        mockMapping(development, 0L);
        mockMapping(humanResources, 0L);

        CursorPageResponseDto<DepartmentResponseDto> result =
                departmentService.findAll(
                        null, null, null, null, null, 2
                );

        assertEquals(2, result.content().size());
        assertFalse(result.hasNext());
        assertNull(result.nextCursor());
        assertNull(result.nextIdAfter());
    }

    @Test
    void findEmptySearchResult() {
        when(departmentRepository.findByEstablishedDateAsc(
                "없는부서", null, null, PageRequest.of(0, 11)
        )).thenReturn(List.of());

        CursorPageResponseDto<DepartmentResponseDto> result =
                departmentService.findAll(
                        "없는부서", null, null, null, null, 10
                );

        assertTrue(result.content().isEmpty());
        assertEquals(0L, result.totalElements());
        assertFalse(result.hasNext());
        assertNull(result.nextCursor());
        assertNull(result.nextIdAfter());

        verify(departmentRepository, never())
                .countEmployeesByDepartmentIds(anyList());

        verifyNoInteractions(departmentMapper);
    }

    @Test
    void returnEmployeeCount() {
        when(departmentRepository.findByEstablishedDateAsc(
                null, null, null, PageRequest.of(0, 11)
        )).thenReturn(List.of(development, humanResources));

        when(departmentRepository.countByKeyword(null))
                .thenReturn(2L);

        when(departmentRepository.countEmployeesByDepartmentIds(
                List.of(1L, 2L)
        )).thenReturn(List.of(
                new Object[]{1L, 5L},
                new Object[]{2L, 3L}
        ));

        mockMapping(development, 5L);
        mockMapping(humanResources, 3L);

        CursorPageResponseDto<DepartmentResponseDto> result =
                departmentService.findAll(
                        null, null, null, null, null, 10
                );

        assertEquals(5L, result.content().get(0).employeeCount());
        assertEquals(3L, result.content().get(1).employeeCount());
    }

    @Test
    void returnZeroWhenDepartmentHasNoEmployees() {
        when(departmentRepository.findByEstablishedDateAsc(
                null, null, null, PageRequest.of(0, 11)
        )).thenReturn(List.of(finance));

        when(departmentRepository.countByKeyword(null))
                .thenReturn(1L);

        when(departmentRepository.countEmployeesByDepartmentIds(
                List.of(3L)
        )).thenReturn(List.of());

        mockMapping(finance, 0L);

        CursorPageResponseDto<DepartmentResponseDto> result =
                departmentService.findAll(
                        null, null, null, null, null, 10
                );

        assertEquals(0L, result.content().get(0).employeeCount());
    }

    @Test
    void rejectInvalidSortField() {
        BusinessLogicException exception = assertThrows(
                BusinessLogicException.class,
                () -> departmentService.findAll(
                        null, "email", "ASC", null, null, 10
                )
        );

        assertEquals(ExceptionCode.DEPARTMENT_INVALID_SORT_FIELD,
                exception.getExceptionCode());

        verifyNoInteractions(departmentRepository);
    }

    @Test
    void rejectInvalidSortDirection() {
        BusinessLogicException exception = assertThrows(
                BusinessLogicException.class,
                () -> departmentService.findAll(
                        null, "name", "INVALID", null, null, 10
                )
        );

        assertEquals(ExceptionCode.DEPARTMENT_INVALID_SORT_DIRECTION,
                exception.getExceptionCode());

        verifyNoInteractions(departmentRepository);
    }

    @Test
    void rejectPageSizeOverMaximum() {
        BusinessLogicException exception = assertThrows(
                BusinessLogicException.class,
                () -> departmentService.findAll(
                        null, null, null, null, null, 101
                )
        );

        assertEquals(ExceptionCode.DEPARTMENT_INVALID_PAGE_SIZE,
                exception.getExceptionCode());

        verifyNoInteractions(departmentRepository);
    }

    @Test
    void rejectZeroPageSize() {
        BusinessLogicException exception = assertThrows(
                BusinessLogicException.class,
                () -> departmentService.findAll(
                        null, null, null, null, null, 0
                )
        );

        assertEquals(ExceptionCode.DEPARTMENT_INVALID_PAGE_SIZE,
                exception.getExceptionCode());

        verifyNoInteractions(departmentRepository);
    }

    @Test
    void rejectNegativePageSize() {
        BusinessLogicException exception = assertThrows(
                BusinessLogicException.class,
                () -> departmentService.findAll(
                        null, null, null, null, null, -1
                )
        );

        assertEquals(ExceptionCode.DEPARTMENT_INVALID_PAGE_SIZE,
                exception.getExceptionCode());

        verifyNoInteractions(departmentRepository);
    }

    @Test
    void rejectCursorWithoutIdAfter() {
        BusinessLogicException exception = assertThrows(
                BusinessLogicException.class,
                () -> departmentService.findAll(
                        null, "name", "ASC", "개발팀", null, 10
                )
        );

        assertEquals(ExceptionCode.DEPARTMENT_INVALID_CURSOR_PAIR,
                exception.getExceptionCode());

        verifyNoInteractions(departmentRepository);
    }

    @Test
    void rejectIdAfterWithoutCursor() {
        BusinessLogicException exception = assertThrows(
                BusinessLogicException.class,
                () -> departmentService.findAll(
                        null, "name", "ASC", null, 1L, 10
                )
        );

        assertEquals(ExceptionCode.DEPARTMENT_INVALID_CURSOR_PAIR,
                exception.getExceptionCode());

        verifyNoInteractions(departmentRepository);
    }

    @Test
    void rejectBlankCursor() {
        BusinessLogicException exception = assertThrows(
                BusinessLogicException.class,
                () -> departmentService.findAll(
                        null, "name", "ASC", " ", 1L, 10
                )
        );

        assertEquals(ExceptionCode.DEPARTMENT_EMPTY_CURSOR,
                exception.getExceptionCode());

        verifyNoInteractions(departmentRepository);
    }

    @Test
    void rejectInvalidIdAfter() {
        BusinessLogicException exception = assertThrows(
                BusinessLogicException.class,
                () -> departmentService.findAll(
                        null, "name", "ASC", "개발팀", -1L, 10
                )
        );

        assertEquals(ExceptionCode.DEPARTMENT_INVALID_ID_AFTER,
                exception.getExceptionCode());

        verifyNoInteractions(departmentRepository);
    }

    @Test
    void rejectInvalidDateCursor() {
        BusinessLogicException exception = assertThrows(
                BusinessLogicException.class,
                () -> departmentService.findAll(
                        null, "establishedDate", "ASC",
                        "잘못된날짜", 1L, 10
                )
        );

        assertEquals(ExceptionCode.DEPARTMENT_INVALID_DATE_CURSOR,
                exception.getExceptionCode());

        verifyNoInteractions(departmentRepository);
    }

    @Test
    void acceptLowerCaseSortDirection() {
        when(departmentRepository.findByNameDesc(
                null, null, null, PageRequest.of(0, 11)
        )).thenReturn(List.of());

        departmentService.findAll(
                null, "name", "desc", null, null, 10
        );

        verify(departmentRepository).findByNameDesc(
                null, null, null, PageRequest.of(0, 11)
        );
    }
}
