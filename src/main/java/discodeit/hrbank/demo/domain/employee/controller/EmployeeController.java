package discodeit.hrbank.demo.domain.employee.controller;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

import discodeit.hrbank.demo.domain.employee.dto.EmployeeCreateRequestDto;
import discodeit.hrbank.demo.domain.employee.dto.EmployeeResponseDto;
import discodeit.hrbank.demo.domain.employee.dto.EmployeeSearchRequestDto;
import discodeit.hrbank.demo.domain.employee.dto.EmployeeUpdateRequestDto;
import discodeit.hrbank.demo.domain.employee.service.EmployeeService;
import discodeit.hrbank.demo.domain.global.dto.CursorPageResponseDto;
import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/employees")
public class EmployeeController {

    private final EmployeeService employeeService;

    @PostMapping
    public ResponseEntity<EmployeeResponseDto> createEmployee(@RequestBody EmployeeCreateRequestDto employeeCreateRequestDto) {
        EmployeeResponseDto employee = employeeService.create(employeeCreateRequestDto, null);
        return ResponseEntity.ok(employee);
    }

    @GetMapping("/{id}")
    public ResponseEntity<EmployeeResponseDto> findEmployee(@PathVariable Long id) {
        EmployeeResponseDto employee = employeeService.findById(id);
        return ResponseEntity.ok(employee);
    }

    @PatchMapping("/{id}")
    public ResponseEntity<EmployeeResponseDto> updateEmployee(@PathVariable Long id, @RequestBody EmployeeUpdateRequestDto employeeUpdateRequestDto) {
        EmployeeResponseDto employee = employeeService.update(id, employeeUpdateRequestDto, null);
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
                nameOrEmail,
                employeeNumber,
                departmentName,
                position,
                hireDateFrom,
                hireDateTo,
                status,
                idAfter,
                cursor,
                size,
                sortField,
                sortDirection
        );

        return ResponseEntity.ok(employeeService.findAllEmployees(request));

    }

}
