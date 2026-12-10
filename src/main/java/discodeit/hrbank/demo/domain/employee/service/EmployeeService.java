package discodeit.hrbank.demo.domain.employee.service;

import discodeit.hrbank.demo.domain.department.entity.Department;
import discodeit.hrbank.demo.domain.department.repository.DepartmentRepository;
import discodeit.hrbank.demo.domain.employee.dto.EmployeeCreateRequestDto;
import discodeit.hrbank.demo.domain.employee.dto.EmployeeResponseDto;
import discodeit.hrbank.demo.domain.employee.entity.Employee;
import discodeit.hrbank.demo.domain.employee.mapper.EmployeeMapper;
import discodeit.hrbank.demo.domain.employee.repository.EmployeeRepository;
import discodeit.hrbank.demo.domain.file.dto.BinaryContentCreateRequsetDto;
import discodeit.hrbank.demo.domain.file.dto.BinaryContentResponseDto;
import discodeit.hrbank.demo.domain.file.entity.BinaryContent;
import discodeit.hrbank.demo.domain.file.mapper.BinaryContentMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.NoSuchElementException;
import java.util.Optional;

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
        Optional<Employee> employee = employeeRepository.findById(id);
        if(employee.isPresent()) {
            return employeeMapper.toDto(employee.get());
        } else {
            throw new NoSuchElementException("Employee not found");
        }
    }

}
