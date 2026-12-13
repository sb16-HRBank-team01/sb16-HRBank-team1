package discodeit.hrbank.demo.domain.department.service;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import discodeit.hrbank.demo.domain.department.dto.DepartmentCreateRequestDto;
import discodeit.hrbank.demo.domain.department.dto.DepartmentResponseDto;
import discodeit.hrbank.demo.domain.department.dto.DepartmentUpdateRequestDto;
import discodeit.hrbank.demo.domain.department.entity.Department;
import discodeit.hrbank.demo.domain.department.mapper.DepartmentMapper;
import discodeit.hrbank.demo.domain.department.repository.DepartmentRepository;
import discodeit.hrbank.demo.domain.global.dto.CursorPageResponseDto;
import discodeit.hrbank.demo.global.exception.BusinessLogicException;
import discodeit.hrbank.demo.global.exception.ExceptionCode;
import lombok.RequiredArgsConstructor;

import discodeit.hrbank.demo.domain.department.dto.DepartmentCreateRequestDto;
import discodeit.hrbank.demo.domain.department.dto.DepartmentResponseDto;
import discodeit.hrbank.demo.domain.department.dto.DepartmentUpdateRequestDto;
import discodeit.hrbank.demo.domain.department.entity.Department;
import discodeit.hrbank.demo.domain.department.mapper.DepartmentMapper;
import discodeit.hrbank.demo.domain.department.repository.DepartmentRepository;
import discodeit.hrbank.demo.domain.global.dto.CursorPageResponseDto;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class DepartmentService {

    private static final int DEFAULT_PAGE_SIZE = 10;
    private static final int MAX_PAGE_SIZE = 100;

    private final DepartmentRepository departmentRepository;
    private final DepartmentMapper departmentMapper;

    @Transactional
    public DepartmentResponseDto create(DepartmentCreateRequestDto request) {
        validateName(request.name());
        validateDescription(request.description());
        validateEstablishedDate(request.establishedDate());

        if (departmentRepository.existsByName(request.name())) {
            throw new BusinessLogicException(
                    ExceptionCode.DEPARTMENT_NAME_DUPLICATED
            );
        }

        Department department = new Department(
                request.name(),
                request.description(),
                request.establishedDate()
        );

        return departmentMapper.toDto(
                departmentRepository.save(department), 0L
        );
    }

    @Transactional
    public DepartmentResponseDto update(
            Long id, DepartmentUpdateRequestDto request
    ) {
        Department department = findDepartment(id);

        if (request.nameProvided()) {
            validateName(request.name());

            if (departmentRepository.existsByNameAndIdNot(request.name(), id)) {
                throw new BusinessLogicException(
                        ExceptionCode.DEPARTMENT_NAME_DUPLICATED
                );
            }

            department.updateName(request.name());
        }

        if (request.descriptionProvided()) {
            validateDescription(request.description());
            department.updateDescription(request.description());
        }

        if (request.establishedDateProvided()) {
            validateEstablishedDate(request.establishedDate());
            department.updateEstablishedDate(request.establishedDate());
        }

        return departmentMapper.toDto(
                department,
                departmentRepository.countEmployeesByDepartmentId(id)
        );
    }

    @Transactional
    public void delete(Long id) {
        Department department = findDepartment(id);

        if (departmentRepository.countEmployeesByDepartmentId(id) > 0) {
            throw new BusinessLogicException(
                    ExceptionCode.DEPARTMENT_HAS_EMPLOYEES
            );
        }

        departmentRepository.delete(department);
    }

    @Transactional(readOnly = true)
    public CursorPageResponseDto<DepartmentResponseDto> findAll(
            String nameOrDescription,
            String sortField,
            String sortDirection,
            String cursor,
            Long idAfter,
            Integer size
    ) {
        int pageSize = size == null ? DEFAULT_PAGE_SIZE : size;

        String keyword = normalizeKeyword(nameOrDescription);
        String resolvedSortField = sortField == null
                ? "establishedDate" : sortField;
        String resolvedSortDirection = sortDirection == null
                ? "ASC" : sortDirection.toUpperCase(Locale.ROOT);

        validateListCondition(
                resolvedSortField, resolvedSortDirection,
                cursor, idAfter, pageSize
        );

        List<Department> departments = findDepartments(
                keyword, resolvedSortField, resolvedSortDirection,
                cursor, idAfter, pageSize
        );

        boolean hasNext = departments.size() > pageSize;

        List<Department> pageContent = List.copyOf(
                departments.subList(0, Math.min(departments.size(), pageSize))
        );

        List<DepartmentResponseDto> content = mapToResponseDtos(pageContent);

        Department lastDepartment = hasNext && !pageContent.isEmpty()
                ? pageContent.get(pageContent.size() - 1)
                : null;

        String nextCursor = lastDepartment == null
                ? null
                : createNextCursor(lastDepartment, resolvedSortField);

        Long nextIdAfter = lastDepartment == null
                ? null : lastDepartment.getId();

        return new CursorPageResponseDto<>(
                content,
                nextCursor,
                nextIdAfter,
                pageSize,
                departmentRepository.countByKeyword(keyword),
                hasNext
        );
    }

    public DepartmentResponseDto findById(Long id) {
        Department department = findDepartment(id);
        return mapToResponseDtos(List.of(department)).get(0);
    }

    private Department findDepartment(Long id) {
        return departmentRepository.findById(id)
                .orElseThrow(() ->
                        new BusinessLogicException(
                                ExceptionCode.DEPARTMENT_NOT_FOUND
                        )
                );
    }

    private void validateName(String name) {
        if (name == null || name.isBlank()) {
            throw new BusinessLogicException(
                    ExceptionCode.DEPARTMENT_NAME_REQUIRED
            );
        }

        if (name.length() > 100) {
            throw new BusinessLogicException(
                    ExceptionCode.DEPARTMENT_NAME_TOO_LONG
            );
        }
    }

    private void validateDescription(String description) {
        if (description != null && description.length() > 255) {
            throw new BusinessLogicException(
                    ExceptionCode.DEPARTMENT_DESCRIPTION_TOO_LONG
            );
        }
    }

    private void validateEstablishedDate(LocalDate establishedDate) {
        if (establishedDate == null) {
            throw new BusinessLogicException(
                    ExceptionCode.DEPARTMENT_ESTABLISHED_DATE_REQUIRED
            );
        }
    }

    private String normalizeKeyword(String keyword) {
        return keyword == null || keyword.isBlank()
                ? null : keyword.strip();
    }

    private void validateListCondition(
            String sortField,
            String sortDirection,
            String cursor,
            Long idAfter,
            int size
    ) {
        if (!"name".equals(sortField) && !"establishedDate".equals(sortField)) {
            throw new BusinessLogicException(
                    ExceptionCode.DEPARTMENT_INVALID_SORT_FIELD
            );
        }

        if (!"ASC".equals(sortDirection) && !"DESC".equals(sortDirection)) {
            throw new BusinessLogicException(
                    ExceptionCode.DEPARTMENT_INVALID_SORT_DIRECTION
            );
        }

        if (size < 1 || size > MAX_PAGE_SIZE) {
            throw new BusinessLogicException(
                    ExceptionCode.DEPARTMENT_INVALID_PAGE_SIZE
            );
        }

        if ((cursor == null) != (idAfter == null)) {
            throw new BusinessLogicException(
                    ExceptionCode.DEPARTMENT_INVALID_CURSOR_PAIR
            );
        }

        if (cursor != null && cursor.isBlank()) {
            throw new BusinessLogicException(
                    ExceptionCode.DEPARTMENT_EMPTY_CURSOR
            );
        }

        if (idAfter != null && idAfter <= 0) {
            throw new BusinessLogicException(
                    ExceptionCode.DEPARTMENT_INVALID_ID_AFTER
            );
        }

        if ("establishedDate".equals(sortField) && cursor != null) {
            try {
                LocalDate.parse(cursor);
            } catch (DateTimeParseException e) {
                throw new BusinessLogicException(
                        ExceptionCode.DEPARTMENT_INVALID_DATE_CURSOR, e
                );
            }
        }
    }

    private List<Department> findDepartments(
            String keyword,
            String sortField,
            String sortDirection,
            String cursor,
            Long idAfter,
            int size
    ) {
        Pageable pageable = PageRequest.of(0, size + 1);
        boolean ascending = "ASC".equals(sortDirection);

        if ("name".equals(sortField)) {
            return ascending
                    ? departmentRepository.findByNameAsc(
                    keyword, cursor, idAfter, pageable)
                    : departmentRepository.findByNameDesc(
                    keyword, cursor, idAfter, pageable);
        }

        LocalDate dateCursor = cursor == null
                ? null : LocalDate.parse(cursor);

        return ascending
                ? departmentRepository.findByEstablishedDateAsc(
                keyword, dateCursor, idAfter, pageable)
                : departmentRepository.findByEstablishedDateDesc(
                keyword, dateCursor, idAfter, pageable);
    }

    private Map<Long, Long> getEmployeeCountMap(List<Department> departments) {
        if (departments.isEmpty()) {
            return Map.of();
        }

        List<Long> departmentIds = departments.stream()
                .map(Department::getId)
                .toList();

        Map<Long, Long> employeeCountMap = new HashMap<>();

        for (Object[] result :
                departmentRepository.countEmployeesByDepartmentIds(departmentIds)) {
            employeeCountMap.put(
                    ((Number) result[0]).longValue(),
                    ((Number) result[1]).longValue()
            );
        }

        return employeeCountMap;
    }

    private List<DepartmentResponseDto> mapToResponseDtos(
            List<Department> departments
    ) {
        Map<Long, Long> employeeCountMap = getEmployeeCountMap(departments);

        return departments.stream()
                .map(department -> departmentMapper.toDto(
                        department,
                        employeeCountMap.getOrDefault(department.getId(), 0L)
                ))
                .toList();
    }

    private String createNextCursor(Department department, String sortField) {
        return "name".equals(sortField)
                ? department.getName()
                : department.getEstablishedDate().toString();
    }
}