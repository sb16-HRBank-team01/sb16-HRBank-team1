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
import java.util.NoSuchElementException;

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
    public DepartmentResponseDto create(
            DepartmentCreateRequestDto request
    ) {
        if (request.name() == null || request.name().isBlank()) {
            throw new IllegalArgumentException("부서명은 필수입니다.");
        }

        if (request.name().length() > 100) {
            throw new IllegalArgumentException("부서명은 100자 이하여야 합니다.");
        }

        if (request.description() != null
                && request.description().length() > 255) {
            throw new IllegalArgumentException("부서 설명은 255자 이하여야 합니다.");
        }

        if (request.establishedDate() == null) {
            throw new IllegalArgumentException("설립일은 필수입니다.");
        }

        if (departmentRepository.existsByName(request.name())) {
            throw new IllegalArgumentException("이미 존재하는 부서명입니다.");
        }

        Department department = new Department(
                request.name(),
                request.description(),
                request.establishedDate()
        );

        Department savedDepartment =
                departmentRepository.save(department);

        return departmentMapper.toDto(savedDepartment, 0L);
    }

    @Transactional
    public DepartmentResponseDto update(
            Long id,
            DepartmentUpdateRequestDto request
    ) {
        Department department = departmentRepository.findById(id)
                .orElseThrow(() ->
                        new NoSuchElementException("존재하지 않는 부서입니다.")
                );

        if (request.nameProvided()) {
            String name = request.name();

            if (name == null || name.isBlank()) {
                throw new IllegalArgumentException("부서명은 필수입니다.");
            }

            if (name.length() > 100) {
                throw new IllegalArgumentException("부서명은 100자 이하여야 합니다.");
            }

            if (departmentRepository.existsByNameAndIdNot(name, id)) {
                throw new IllegalArgumentException("이미 존재하는 부서명입니다.");
            }

            department.updateName(name);
        }

        if (request.descriptionProvided()) {
            String description = request.description();

            if (description != null && description.length() > 255) {
                throw new IllegalArgumentException("부서 설명은 255자 이하여야 합니다.");
            }

            department.updateDescription(description);
        }

        if (request.establishedDateProvided()) {
            if (request.establishedDate() == null) {
                throw new IllegalArgumentException("설립일은 필수입니다.");
            }

            department.updateEstablishedDate(
                    request.establishedDate()
            );
        }

        long employeeCount =
                departmentRepository.countEmployeesByDepartmentId(id);

        return departmentMapper.toDto(department, employeeCount);
    }

    @Transactional
    public void delete(Long id) {
        Department department = departmentRepository.findById(id)
                .orElseThrow(() ->
                        new NoSuchElementException("존재하지 않는 부서입니다.")
                );

        long employeeCount =
                departmentRepository.countEmployeesByDepartmentId(id);

        if (employeeCount > 0) {
            throw new IllegalArgumentException(
                    "소속 직원이 존재하는 부서는 삭제할 수 없습니다."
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
        int pageSize = resolvePageSize(size);

        String keyword = normalizeKeyword(nameOrDescription);
        String resolvedSortField = resolveSortField(sortField);
        String resolvedSortDirection = resolveSortDirection(sortDirection);

        validateListCondition(
                resolvedSortField,
                resolvedSortDirection,
                cursor,
                idAfter,
                pageSize
        );

        List<Department> departments = findDepartments(
                keyword,
                resolvedSortField,
                resolvedSortDirection,
                cursor,
                idAfter,
                pageSize
        );

        boolean hasNext = hasNextPage(departments, pageSize);

        List<Department> pageContent =
                extractPageContent(departments, pageSize);

        List<DepartmentResponseDto> content =
                mapToResponseDtos(pageContent);

        String nextCursor = createNextCursor(
                pageContent,
                resolvedSortField,
                hasNext
        );

        Long nextIdAfter = createNextIdAfter(
                pageContent,
                hasNext
        );

        long totalElements =
                departmentRepository.countByKeyword(keyword);

        return new CursorPageResponseDto<>(
                content,
                nextCursor,
                nextIdAfter,
                pageSize,
                totalElements,
                hasNext
        );
    }

    private int resolvePageSize(Integer size) {
        return size == null ? DEFAULT_PAGE_SIZE : size;
    }

    private String normalizeKeyword(String nameOrDescription) {
        if (nameOrDescription == null
                || nameOrDescription.isBlank()) {
            return null;
        }

        return nameOrDescription.strip();
    }

    private String resolveSortField(String sortField) {
        return sortField == null
                ? "establishedDate"
                : sortField;
    }

    private String resolveSortDirection(String sortDirection) {
        return sortDirection == null
                ? "ASC"
                : sortDirection.toUpperCase(Locale.ROOT);
    }

    private void validateListCondition(
            String sortField,
            String sortDirection,
            String cursor,
            Long idAfter,
            int size
    ) {
        if (!"name".equals(sortField)
                && !"establishedDate".equals(sortField)) {
            throw new IllegalArgumentException(
                    "지원하지 않는 정렬 필드입니다."
            );
        }

        if (!"ASC".equals(sortDirection)
                && !"DESC".equals(sortDirection)) {
            throw new IllegalArgumentException(
                    "지원하지 않는 정렬 방향입니다."
            );
        }

        if (size < 1 || size > MAX_PAGE_SIZE) {
            throw new IllegalArgumentException(
                    "페이지 크기는 1 이상 100 이하여야 합니다."
            );
        }

        if ((cursor == null) != (idAfter == null)) {
            throw new IllegalArgumentException(
                    "cursor와 idAfter는 함께 전달해야 합니다."
            );
        }

        if (cursor != null && cursor.isBlank()) {
            throw new IllegalArgumentException(
                    "cursor는 비어 있을 수 없습니다."
            );
        }

        if (idAfter != null && idAfter <= 0) {
            throw new IllegalArgumentException(
                    "idAfter는 양수여야 합니다."
            );
        }

        if ("establishedDate".equals(sortField)
                && cursor != null) {
            try {
                LocalDate.parse(cursor);
            } catch (DateTimeParseException e) {
                throw new IllegalArgumentException(
                        "설립일 cursor는 yyyy-MM-dd 형식이어야 합니다."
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
            if (ascending) {
                return departmentRepository.findByNameAsc(
                        keyword,
                        cursor,
                        idAfter,
                        pageable
                );
            }

            return departmentRepository.findByNameDesc(
                    keyword,
                    cursor,
                    idAfter,
                    pageable
            );
        }

        LocalDate dateCursor = cursor == null
                ? null
                : LocalDate.parse(cursor);

        if (ascending) {
            return departmentRepository.findByEstablishedDateAsc(
                    keyword,
                    dateCursor,
                    idAfter,
                    pageable
            );
        }

        return departmentRepository.findByEstablishedDateDesc(
                keyword,
                dateCursor,
                idAfter,
                pageable
        );
    }

    private boolean hasNextPage(
            List<Department> departments,
            int size
    ) {
        return departments.size() > size;
    }

    private List<Department> extractPageContent(
            List<Department> departments,
            int size
    ) {
        if (hasNextPage(departments, size)) {
            return List.copyOf(departments.subList(0, size));
        }

        return List.copyOf(departments);
    }

    private Map<Long, Long> getEmployeeCountMap(
            List<Department> departments
    ) {
        if (departments.isEmpty()) {
            return Map.of();
        }

        List<Long> departmentIds = departments.stream()
                .map(Department::getId)
                .toList();

        List<Object[]> results =
                departmentRepository.countEmployeesByDepartmentIds(
                        departmentIds
                );

        Map<Long, Long> employeeCountMap = new HashMap<>();

        for (Object[] result : results) {
            Long departmentId = ((Number) result[0]).longValue();
            Long employeeCount = ((Number) result[1]).longValue();

            employeeCountMap.put(departmentId, employeeCount);
        }

        return employeeCountMap;
    }

    private List<DepartmentResponseDto> mapToResponseDtos(
            List<Department> departments
    ) {
        Map<Long, Long> employeeCountMap =
                getEmployeeCountMap(departments);

        return departments.stream()
                .map(department -> departmentMapper.toDto(
                        department,
                        employeeCountMap.getOrDefault(
                                department.getId(),
                                0L
                        )
                ))
                .toList();
    }

    private String createNextCursor(
            List<Department> departments,
            String sortField,
            boolean hasNext
    ) {
        if (!hasNext || departments.isEmpty()) {
            return null;
        }

        Department lastDepartment =
                departments.get(departments.size() - 1);

        if ("name".equals(sortField)) {
            return lastDepartment.getName();
        }

        return lastDepartment.getEstablishedDate().toString();
    }

    private Long createNextIdAfter(
            List<Department> departments,
            boolean hasNext
    ) {
        if (!hasNext || departments.isEmpty()) {
            return null;
        }

        Department lastDepartment =
                departments.get(departments.size() - 1);

        return lastDepartment.getId();
    }
}