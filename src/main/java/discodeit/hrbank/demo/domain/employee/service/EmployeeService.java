package discodeit.hrbank.demo.domain.employee.service;

import discodeit.hrbank.demo.domain.backup.dto.BackupHistorySearchRequestDto;
import discodeit.hrbank.demo.domain.backup.dto.CursorPageResponseBackupDto;
import discodeit.hrbank.demo.domain.department.entity.Department;
import discodeit.hrbank.demo.domain.department.repository.DepartmentRepository;
import discodeit.hrbank.demo.domain.employee.dto.EmployeeCreateRequestDto;
import discodeit.hrbank.demo.domain.employee.dto.EmployeeResponseDto;
import discodeit.hrbank.demo.domain.employee.dto.EmployeeSearchRequestDto;
import discodeit.hrbank.demo.domain.employee.dto.EmployeeUpdateRequestDto;
import discodeit.hrbank.demo.domain.employee.entity.Employee;
import discodeit.hrbank.demo.domain.employee.entity.EmployeeStatus;
import discodeit.hrbank.demo.domain.employee.mapper.EmployeeMapper;
import discodeit.hrbank.demo.domain.employee.repository.EmployeeRepository;
import discodeit.hrbank.demo.domain.file.dto.BinaryContentCreateRequsetDto;
import discodeit.hrbank.demo.domain.file.dto.BinaryContentResponseDto;
import discodeit.hrbank.demo.domain.file.entity.BinaryContent;
import discodeit.hrbank.demo.domain.file.mapper.BinaryContentMapper;
import discodeit.hrbank.demo.global.dto.CursorPageResponseDto;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.NoSuchElementException;

@Service
@RequiredArgsConstructor
@Transactional
public class EmployeeService {

    private final EmployeeRepository employeeRepository;
    private final DepartmentRepository departmentRepository;
    private final EmployeeMapper employeeMapper;
    private final BinaryContentMapper binaryContentMapper;


    public EmployeeResponseDto create(EmployeeCreateRequestDto employeeCreateRequestDto, BinaryContentCreateRequsetDto binaryContentCreateRequestDto) {
        Department department = departmentRepository.findById(employeeCreateRequestDto.departmentId())
                .orElseThrow(() -> new NoSuchElementException("Department not found"));

        if(employeeRepository.findByEmail(employeeCreateRequestDto.email()).isPresent()) {
            throw new IllegalStateException("Employee's email already exists");
        }

//        BinaryContent binaryContent = new BinaryContent(
//                binaryContentCreateRequestDto.fileName(),
//                binaryContentCreateRequestDto.fileType(),
//                binaryContentCreateRequestDto.size(),
//                binaryContentCreateRequestDto.storagePath()
//        );

        BinaryContent binaryContent = null;

        BinaryContentResponseDto response = binaryContentMapper.toDto(binaryContent);

        Employee employee = new Employee(
                employeeCreateRequestDto.name(),
                employeeCreateRequestDto.email(),
                department,
                employeeCreateRequestDto.position(),
                employeeCreateRequestDto.hireDate(),
                binaryContent
        );

        employeeRepository.save(employee);
        return employeeMapper.toDto(employee);
    }

    @Transactional(readOnly = true)
    public EmployeeResponseDto findById(Long id) {
        Employee employee = employeeRepository.findWithDepartmentById(id)
                .orElseThrow(() -> new NoSuchElementException("Employee not found"));
        return employeeMapper.toDto(employee);
    }

    public EmployeeResponseDto update(Long id, EmployeeUpdateRequestDto employeeUpdateRequestDto, BinaryContentCreateRequsetDto binaryContentCreateRequestDto) {
        Employee employee = employeeRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Employee not found"));
        String name = employeeUpdateRequestDto.name();
        String email = employeeUpdateRequestDto.email();
        Long departmentId = employeeUpdateRequestDto.departmentId();
        String position = employeeUpdateRequestDto.position();
        LocalDate hireDate = employeeUpdateRequestDto.hireDate();
        EmployeeStatus status = employeeUpdateRequestDto.status();

        if (employeeRepository.existsByEmailAndIdNot(email, employee.getId())) {
            throw new IllegalStateException("Employee email already exists");
        }

        Department department = employee.getDepartment();
        if (departmentId != null) {
            department = departmentRepository.findById(departmentId).orElseThrow(() -> new NoSuchElementException("Department not found"));
        }

        BinaryContent binaryContent = null;

        BinaryContentResponseDto response = binaryContentMapper.toDto(binaryContent);

        employee.update(name, email, department, position, hireDate, status, binaryContent);

        return employeeMapper.toDto(employee);
    }

    @Transactional(readOnly = true)
    public CursorPageResponseDto<EmployeeResponseDto> findAllEmployees(EmployeeSearchRequestDto request) {
        List<Employee> employees = employeeRepository.findBySearchCondition(request);

        boolean hasNext = employees.size() > request.size();

        List<Employee> pageContent = employees.subList(0, Math.min(employees.size(), request.size()));

        List<EmployeeResponseDto> content = pageContent.stream()
                .map(employeeMapper::toDto)
                .toList();

        Employee lastEmployee = hasNext
                ? pageContent.get(pageContent.size() - 1)
                : null;

        String nextCursor = lastEmployee == null
                ? null
                : createNextCursor(
                lastEmployee,
                request.sortField()
        );

        Long nextIdAfter = lastEmployee == null
                ? null
                : lastEmployee.getId();

        long totalElements =
                employeeRepository.countBySearchCondition(request);

        return new CursorPageResponseDto<>(
                content,
                nextCursor,
                nextIdAfter,
                request.size(),
                totalElements,
                hasNext
        );
    }

    private String createNextCursor(
            Employee employee,
            EmployeeSearchRequestDto.SortField sortField
    ) {
        return switch (sortField) {
            case NAME -> employee.getName();

            case EMPLOYEE_NUMBER -> employee.getEmployeeNumber();

            case HIRE_DATE -> employee.getHireDate().toString();
        };
    }

}
