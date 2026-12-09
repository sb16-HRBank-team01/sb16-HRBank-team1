package discodeit.hrbank.demo.domain.department.service;

import discodeit.hrbank.demo.domain.department.dto.DepartmentCreateRequestDto;
import discodeit.hrbank.demo.domain.department.dto.DepartmentResponseDto;
import discodeit.hrbank.demo.domain.department.dto.DepartmentUpdateRequestDto;
import discodeit.hrbank.demo.domain.department.entity.Department;
import discodeit.hrbank.demo.domain.department.mapper.DepartmentMapper;
import discodeit.hrbank.demo.domain.department.repository.DepartmentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.NoSuchElementException;

@Service
@RequiredArgsConstructor
public class DepartmentService {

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

        if (request.isNameProvided()) {
            String name = request.getName();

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

        if (request.isDescriptionProvided()) {
            String description = request.getDescription();

            if (description != null && description.length() > 255) {
                throw new IllegalArgumentException("부서 설명은 255자 이하여야 합니다.");
            }

            department.updateDescription(description);
        }

        if (request.isEstablishedDateProvided()) {
            if (request.getEstablishedDate() == null) {
                throw new IllegalArgumentException("설립일은 필수입니다.");
            }

            department.updateEstablishedDate(
                    request.getEstablishedDate()
            );
        }

        long employeeCount =
                departmentRepository.countEmployeesByDepartmentId(id);

        return departmentMapper.toDto(department, employeeCount);
    }
}