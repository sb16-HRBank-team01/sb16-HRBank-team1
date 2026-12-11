package discodeit.hrbank.demo.domain.employee.controller;

import discodeit.hrbank.demo.domain.employee.dto.EmployeeCreateRequestDto;
import discodeit.hrbank.demo.domain.employee.dto.EmployeeResponseDto;
import discodeit.hrbank.demo.domain.employee.service.EmployeeService;
import discodeit.hrbank.demo.domain.file.dto.FileSaveRequestDto;
import discodeit.hrbank.demo.domain.file.exception.FileStorageException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Encoding;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/employees")
public class EmployeeController {

    private final EmployeeService employeeService;

    @Operation(
            summary = "직원 등록",
            requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    content = @Content(
                            mediaType = MediaType.MULTIPART_FORM_DATA_VALUE,
                            encoding = @Encoding(
                                    name = "employee",
                                    contentType = MediaType.APPLICATION_JSON_VALUE
                            )
                    )
            )
    )
    @ApiResponse(
            responseCode = "201",
            description = "직원 등록 성공"
    )
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<EmployeeResponseDto> createEmployee(
            @RequestPart("employee")
            EmployeeCreateRequestDto employeeCreateRequestDto,

            @RequestPart(value = "profileImage", required = false)
            MultipartFile profileImage
    ) {
        FileSaveRequestDto profileImageRequest =
                toFileSaveRequest(profileImage);

        EmployeeResponseDto employee =
                employeeService.create(
                        employeeCreateRequestDto,
                        profileImageRequest
                );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(employee);
    }

    @GetMapping("/{id}")
    public ResponseEntity<EmployeeResponseDto> findEmployee(
            @PathVariable Long id
    ) {
        EmployeeResponseDto employee =
                employeeService.findById(id);

        return ResponseEntity.ok(employee);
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
            throw new FileStorageException(
                    "Failed to read profile image.",
                    e
            );
        }
    }
}