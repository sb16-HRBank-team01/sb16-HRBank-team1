package discodeit.hrbank.demo.domain.employee.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.multipart.MultipartFile;

import discodeit.hrbank.demo.domain.employee.dto.EmployeeCreateRequestDto;
import discodeit.hrbank.demo.domain.employee.dto.EmployeeResponseDto;
import discodeit.hrbank.demo.domain.employee.dto.EmployeeUpdateRequestDto;
import jakarta.servlet.http.HttpServletRequest;

public interface EmployeeControllerDocs {
    public ResponseEntity<EmployeeResponseDto> createEmployee(
            EmployeeCreateRequestDto employeeCreateRequestDto,
            MultipartFile profileImage,
            HttpServletRequest request
    );

    public ResponseEntity<EmployeeResponseDto> findEmployee(Long id);

    public ResponseEntity<EmployeeResponseDto> updateEmployee(
            Long id,
            EmployeeUpdateRequestDto employeeUpdateRequestDto,
            MultipartFile profileImage,
            HttpServletRequest request
    );

    public ResponseEntity<Void> deleteEmployee(
            Long id,
            String memo, HttpServletRequest request
    );
}
