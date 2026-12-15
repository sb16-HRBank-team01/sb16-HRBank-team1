package discodeit.hrbank.demo.domain.employee.service;

import discodeit.hrbank.demo.domain.department.entity.Department;
import discodeit.hrbank.demo.domain.department.repository.DepartmentRepository;
import discodeit.hrbank.demo.domain.employee.dto.EmployeeCreateRequestDto;
import discodeit.hrbank.demo.domain.employee.dto.EmployeeCursorCodec;
import discodeit.hrbank.demo.domain.employee.dto.EmployeeResponseDto;
import discodeit.hrbank.demo.domain.employee.dto.EmployeeSearchRequestDto;
import discodeit.hrbank.demo.domain.employee.dto.EmployeeUpdateRequestDto;
import discodeit.hrbank.demo.domain.employee.entity.Employee;
import discodeit.hrbank.demo.domain.employee.event.EmployeeHireDateChanged;
import discodeit.hrbank.demo.domain.employee.event.EmployeeStatisticsChanged;
import discodeit.hrbank.demo.domain.employee.mapper.EmployeeMapper;
import discodeit.hrbank.demo.domain.employee.repository.EmployeeRepository;
import discodeit.hrbank.demo.domain.file.dto.FileSaveRequestDto;
import discodeit.hrbank.demo.domain.file.dto.FileSaveResponseDto;
import discodeit.hrbank.demo.domain.file.entity.BinaryContent;
import discodeit.hrbank.demo.domain.file.repository.BinaryContentRepository;
import discodeit.hrbank.demo.domain.file.service.FileService;
import discodeit.hrbank.demo.global.dto.CursorPageResponseDto;
import discodeit.hrbank.demo.domain.history.mapper.HistoryMapper;
import discodeit.hrbank.demo.domain.history.service.EmployeeSnapshot;
import discodeit.hrbank.demo.domain.history.service.HistoryService;
import discodeit.hrbank.demo.global.exception.BusinessLogicException;
import discodeit.hrbank.demo.global.exception.ExceptionCode;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class EmployeeService {

    private final EmployeeRepository employeeRepository;
    private final DepartmentRepository departmentRepository;
    private final EmployeeMapper employeeMapper;
    private final FileService fileService;
    private final BinaryContentRepository binaryContentRepository;
    private final HistoryService historyService;
    private final HistoryMapper historyMapper;
    private final ApplicationEventPublisher events;

    public EmployeeResponseDto create(EmployeeCreateRequestDto employeeCreateRequestDto,
                                      FileSaveRequestDto profileImageRequest, String ipAddress) {
        Department department = departmentRepository.findById(
                        employeeCreateRequestDto.departmentId())
                .orElseThrow(() -> new BusinessLogicException(ExceptionCode.DEPARTMENT_NOT_FOUND));

        BinaryContent profileImage = saveProfileImage(profileImageRequest);

        Employee employee = new Employee(employeeCreateRequestDto.name(),
                employeeCreateRequestDto.email(), department, employeeCreateRequestDto.position(),
                employeeCreateRequestDto.hireDate(), profileImage);

        Employee savedEmployee = employeeRepository.saveAndFlush(employee);

        //직원 등록 변경이력 기록
        historyService.recordCreated(savedEmployee, employeeCreateRequestDto.memo(), ipAddress);
        events.publishEvent(new EmployeeHireDateChanged(savedEmployee.getEmployeeNumber(), null,
                savedEmployee.getHireDate(), savedEmployee.getStatus()));
        events.publishEvent(new EmployeeStatisticsChanged());
        return employeeMapper.toDto(savedEmployee);
    }

    @Transactional(readOnly = true)
    public EmployeeResponseDto findById(Long id) {
        Employee employee = employeeRepository.findWithDepartmentById(id)
                .orElseThrow(() -> new BusinessLogicException(ExceptionCode.EMPLOYEE_NOT_FOUND));
        return employeeMapper.toDto(employee);
    }

    public EmployeeResponseDto update(Long employeeId, EmployeeUpdateRequestDto request,
                                      FileSaveRequestDto profileImageRequest, String ipAddress) {
        Employee employee = employeeRepository.findById(employeeId)
                .orElseThrow(
                        () -> new BusinessLogicException(ExceptionCode.DUPLICATE_EMPLOYEE_EMAIL));

        EmployeeSnapshot before = historyMapper.toSnapshot(employee);

        if (request.email() != null && !request.email().equals(employee.getEmail())) {
            if (employeeRepository.findByEmail(request.email()).isPresent()) {
                throw new BusinessLogicException(ExceptionCode.DUPLICATE_EMPLOYEE_EMAIL);
            }
        }

        Department department = null;

        if (request.departmentId() != null) {
            department = departmentRepository.findById(request.departmentId())
                    .orElseThrow(
                            () -> new BusinessLogicException(ExceptionCode.DEPARTMENT_NOT_FOUND));
        }

        employee.update(request.name(), request.email(), department, request.position(),
                request.hireDate(), request.status());

        replaceProfileImage(employee, profileImageRequest);

        employeeRepository.flush();

        historyService.recordUpdated(before, employee, request.memo(), ipAddress);
        boolean hireDateChanged = !employee.getHireDate().equals(before.hireDate());
        if (hireDateChanged) {
            events.publishEvent(
                    new EmployeeHireDateChanged(employee.getEmployeeNumber(), before.hireDate(),
                            employee.getHireDate(), employee.getStatus()));
        }
        if (hireDateChanged || !employee.getStatus().name().equals(before.status())) {
            events.publishEvent(new EmployeeStatisticsChanged());
        }

        return employeeMapper.toDto(employee);
    }

    @Transactional(readOnly = true)
    public CursorPageResponseDto<EmployeeResponseDto> findAllEmployees(
            EmployeeSearchRequestDto request) {
        List<Employee> employees = employeeRepository.findBySearchCondition(request);

        boolean hasNext = employees.size() > request.size();

        List<Employee> pageContent = employees.subList(0,
                Math.min(employees.size(), request.size()));

        List<EmployeeResponseDto> content = pageContent.stream()
                .map(employeeMapper::toDto)
                .toList();

        Employee lastEmployee = hasNext ? pageContent.get(pageContent.size() - 1) : null;

        String nextCursor = lastEmployee == null ? null : createNextCursor(lastEmployee, request);

        Long nextIdAfter = lastEmployee == null ? null : lastEmployee.getId();

        long totalElements = employeeRepository.countBySearchCondition(request);

        return new CursorPageResponseDto<>(content, nextCursor, nextIdAfter, request.size(),
                totalElements, hasNext);
    }

    private String createNextCursor(Employee employee, EmployeeSearchRequestDto request) {
        String sortValue = switch (request.sortField()) {
            case NAME -> employee.getName();

            case EMPLOYEE_NUMBER -> employee.getEmployeeNumber();

            case HIRE_DATE -> employee.getHireDate().toString();
        };
        return EmployeeCursorCodec.encode(employee.getId(), sortValue, request);
    }

    public void delete(Long employeeId, String memo, String ipAddress) {
        Employee employee = employeeRepository.findById(employeeId)
                .orElseThrow(() -> new BusinessLogicException(ExceptionCode.EMPLOYEE_NOT_FOUND));

        BinaryContent profileImage = employee.getProfileImage();

        Long profileImageId = profileImage == null ? null : profileImage.getId();

        historyService.recordDeleted(employee, memo, ipAddress);

        employeeRepository.delete(employee);
        employeeRepository.flush();
        events.publishEvent(new EmployeeHireDateChanged(employee.getEmployeeNumber(),
                employee.getHireDate(), null, employee.getStatus()));
        events.publishEvent(new EmployeeStatisticsChanged());

        if (profileImageId != null) {
            fileService.delete(profileImageId);
        }
    }

    private void replaceProfileImage(Employee employee, FileSaveRequestDto profileImageRequest) {
        if (profileImageRequest == null) {
            return;
        }

        BinaryContent oldProfileImage = employee.getProfileImage();

        Long oldProfileImageId = oldProfileImage == null ? null : oldProfileImage.getId();

        BinaryContent newProfileImage = saveProfileImage(profileImageRequest);

        employee.updateProfileImage(newProfileImage);

        employeeRepository.flush();

        if (oldProfileImageId != null) {
            fileService.delete(oldProfileImageId);
        }
    }

    private BinaryContent saveProfileImage(FileSaveRequestDto profileImageRequest) {
        if (profileImageRequest == null) {
            return null;
        }

        FileSaveResponseDto savedFile = fileService.save(profileImageRequest);

        return binaryContentRepository.findById(savedFile.id())
                .orElseThrow(() -> new BusinessLogicException(ExceptionCode.FILE_NOT_FOUND,
                        "fileId: " + savedFile.id(), null));
    }
}
