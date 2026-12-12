package discodeit.hrbank.demo.domain.employee.service;

import discodeit.hrbank.demo.domain.department.entity.Department;
import discodeit.hrbank.demo.domain.department.repository.DepartmentRepository;
import discodeit.hrbank.demo.domain.employee.dto.EmployeeCreateRequestDto;
import discodeit.hrbank.demo.domain.employee.dto.EmployeeResponseDto;
import discodeit.hrbank.demo.domain.employee.dto.EmployeeUpdateRequestDto;
import discodeit.hrbank.demo.domain.employee.entity.Employee;
import discodeit.hrbank.demo.domain.employee.mapper.EmployeeMapper;
import discodeit.hrbank.demo.domain.employee.repository.EmployeeRepository;
import discodeit.hrbank.demo.domain.file.dto.FileSaveRequestDto;
import discodeit.hrbank.demo.domain.file.dto.FileSaveResponseDto;
import discodeit.hrbank.demo.domain.file.entity.BinaryContent;
import discodeit.hrbank.demo.domain.file.repository.BinaryContentRepository;
import discodeit.hrbank.demo.domain.file.service.FileService;
import discodeit.hrbank.demo.domain.history.mapper.HistoryMapper;
import discodeit.hrbank.demo.domain.history.service.EmployeeSnapshot;
import discodeit.hrbank.demo.domain.history.service.HistoryService;
import discodeit.hrbank.demo.global.exception.BusinessLogicException;
import discodeit.hrbank.demo.global.exception.ExceptionCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.NoSuchElementException;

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

    public EmployeeResponseDto create(
            EmployeeCreateRequestDto employeeCreateRequestDto,
            FileSaveRequestDto profileImageRequest,
            String ipAddress
    ) {
        Department department = departmentRepository
                .findById(employeeCreateRequestDto.departmentId())
                .orElseThrow(() ->
                        new NoSuchElementException("Department not found")
                );

        if (employeeRepository.findByEmail(
                employeeCreateRequestDto.email()
        ).isPresent()) {
            throw new IllegalStateException(
                    "Employee's email already exists"
            );
        }

        BinaryContent profileImage = saveProfileImage(
                profileImageRequest
        );

        Employee employee = new Employee(
                employeeCreateRequestDto.name(),
                employeeCreateRequestDto.email(),
                department,
                employeeCreateRequestDto.position(),
                employeeCreateRequestDto.hireDate(),
                profileImage
        );

        Employee savedEmployee =
                employeeRepository.saveAndFlush(employee);
        //직원 등록 변경이력 기록
        historyService.recordCreated(
                savedEmployee,
                employeeCreateRequestDto.memo(),
                ipAddress
        );
        return employeeMapper.toDto(savedEmployee);
    }

    @Transactional(readOnly = true)
    public EmployeeResponseDto findById(Long id) {
        Employee employee = employeeRepository
                .findWithDepartmentById(id)
                .orElseThrow(() ->
                        new NoSuchElementException("Employee not found")
                );

        return employeeMapper.toDto(employee);
    }

    public EmployeeResponseDto update(
            Long employeeId,
            EmployeeUpdateRequestDto request,
            FileSaveRequestDto profileImageRequest,
            String ipAddress
    ) {
        Employee employee = employeeRepository
                .findById(employeeId)
                .orElseThrow(() ->
                        new NoSuchElementException("Employee not found")
                );

        EmployeeSnapshot before =
                historyMapper.toSnapshot(employee);

        if (request.email() != null
                && !request.email().equals(employee.getEmail())) {

            if (employeeRepository.findByEmail(
                    request.email()
            ).isPresent()) {
                throw new IllegalStateException(
                        "Employee's email already exists"
                );
            }
        }

        Department department = null;

        if (request.departmentId() != null) {
            department = departmentRepository
                    .findById(request.departmentId())
                    .orElseThrow(() ->
                            new NoSuchElementException(
                                    "Department not found"
                            )
                    );
        }

        employee.update(
                request.name(),
                request.email(),
                department,
                request.position(),
                request.hireDate(),
                request.status()
        );

        replaceProfileImage(
                employee,
                profileImageRequest
        );

        employeeRepository.flush();

        historyService.recordUpdated(
                before,
                employee,
                request.memo(),
                ipAddress
        );

        return employeeMapper.toDto(employee);
    }

    public void delete(
            Long employeeId,
            String memo,
            String ipAddress
    ) {
        Employee employee = employeeRepository
                .findById(employeeId)
                .orElseThrow(() ->
                        new NoSuchElementException("Employee not found")
                );

        BinaryContent profileImage =
                employee.getProfileImage();

        Long profileImageId =
                profileImage == null
                        ? null
                        : profileImage.getId();

        historyService.recordDeleted(
                employee,
                memo,
                ipAddress
        );

        employeeRepository.delete(employee);
        employeeRepository.flush();

        if (profileImageId != null) {
            fileService.delete(profileImageId);
        }
    }

    private void replaceProfileImage(
            Employee employee,
            FileSaveRequestDto profileImageRequest
    ) {
        if (profileImageRequest == null) {
            return;
        }

        BinaryContent oldProfileImage =
                employee.getProfileImage();

        Long oldProfileImageId =
                oldProfileImage == null
                        ? null
                        : oldProfileImage.getId();

        BinaryContent newProfileImage =
                saveProfileImage(profileImageRequest);

        employee.updateProfileImage(newProfileImage);

        employeeRepository.flush();

        if (oldProfileImageId != null) {
            fileService.delete(oldProfileImageId);
        }
    }

    private BinaryContent saveProfileImage(
            FileSaveRequestDto profileImageRequest
    ) {
        if (profileImageRequest == null) {
            return null;
        }

        FileSaveResponseDto savedFile =
                fileService.save(profileImageRequest);

        return binaryContentRepository
                .findById(savedFile.id())
                .orElseThrow(() ->
                        new BusinessLogicException(
                                ExceptionCode.FILE_NOT_FOUND,
                                "fileId: " + savedFile.id(),
                                null
                        )
                );
    }
}