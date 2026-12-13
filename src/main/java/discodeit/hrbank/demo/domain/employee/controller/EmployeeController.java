package discodeit.hrbank.demo.domain.employee.controller;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDate;

import discodeit.hrbank.demo.domain.employee.controller.api.EmployeeControllerApi;
import discodeit.hrbank.demo.domain.employee.dto.EmployeeCreateRequestDto;
import discodeit.hrbank.demo.domain.employee.dto.EmployeeResponseDto;
import discodeit.hrbank.demo.domain.employee.dto.EmployeeSearchRequestDto;
import discodeit.hrbank.demo.domain.employee.dto.EmployeeUpdateRequestDto;
import discodeit.hrbank.demo.domain.employee.service.EmployeeService;
import discodeit.hrbank.demo.domain.file.dto.FileSaveRequestDto;
import discodeit.hrbank.demo.domain.global.dto.CursorPageResponseDto;
import discodeit.hrbank.demo.domain.global.util.ClientIpExtractor;
import discodeit.hrbank.demo.global.exception.BusinessLogicException;
import discodeit.hrbank.demo.global.exception.ExceptionCode;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;


@RestController
@RequiredArgsConstructor
@RequestMapping("/api/employees")
public class EmployeeController implements EmployeeControllerApi {
    private final EmployeeService employeeService;

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<EmployeeResponseDto> createEmployee(
            @Valid
            @RequestPart("employee")
            EmployeeCreateRequestDto employeeCreateRequestDto,

            @RequestPart(value = "profileImage", required = false)
            MultipartFile profileImage,

            HttpServletRequest request
    ) {
        FileSaveRequestDto profileImageRequest =
                toFileSaveRequest(profileImage);

        EmployeeResponseDto employee =
                employeeService.create(
                        employeeCreateRequestDto,
                        profileImageRequest,
                        ClientIpExtractor.extract(request)
                );

        return ResponseEntity.ok(employee);
    }

    @GetMapping("/{id}")
    public ResponseEntity<EmployeeResponseDto> findEmployee(@PathVariable Long id) {
        EmployeeResponseDto employee = employeeService.findById(id);
        return ResponseEntity.ok(employee);
    }

    @GetMapping
    public ResponseEntity<CursorPageResponseDto<EmployeeResponseDto>> findAllEmployees(
            @RequestParam(required = false) String nameOrEmail,
            @RequestParam(required = false) String employeeNumber,
            @RequestParam(required = false) String departmentName,
            @RequestParam(required = false) String position,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hireDateFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hireDateTo,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Long idAfter,
            @RequestParam(required = false) String cursor,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "name") String sortField,
            @RequestParam(defaultValue = "asc") String sortDirection
    ) {
        EmployeeSearchRequestDto request = EmployeeSearchRequestDto.fromSearchParameters(
                nameOrEmail, employeeNumber, departmentName, position,
                hireDateFrom, hireDateTo, status,
                idAfter, cursor, size, sortField, sortDirection
        );
        return ResponseEntity.ok(employeeService.findAllEmployees(request));
    }

    @PatchMapping(
            value = "/{id}",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public ResponseEntity<EmployeeResponseDto> updateEmployee(
            @PathVariable Long id,

            @RequestPart("employee")
            @Valid
            EmployeeUpdateRequestDto employeeUpdateRequestDto,

            @RequestPart(value = "profileImage", required = false)
            MultipartFile profileImage,

            HttpServletRequest request
    ) {
        FileSaveRequestDto profileImageRequest =
                toFileSaveRequest(profileImage);

        EmployeeResponseDto employee =
                employeeService.update(
                        id,
                        employeeUpdateRequestDto,
                        profileImageRequest,
                        ClientIpExtractor.extract(request)
                );

        return ResponseEntity.ok(employee);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteEmployee(
            @PathVariable Long id,

            @RequestParam(required = false)
            String memo,

            HttpServletRequest request
    ) {
        employeeService.delete(
                id,
                memo,
                ClientIpExtractor.extract(request)
        );

        return ResponseEntity.noContent().build();
    }

    private FileSaveRequestDto toFileSaveRequest(
            MultipartFile profileImage
    ) {
        if (profileImage == null || profileImage.isEmpty()) {
            return null;
        }

        try {
            return new FileSaveRequestDto(
                    profileImage.getOriginalFilename(),
                    profileImage.getContentType(),
                    profileImage.getBytes()
            );
        } catch (IOException e) {
            throw new BusinessLogicException(
                    ExceptionCode.PROFILE_IMAGE_READ_FAILED,
                    e
            );
        }
    }
}