package discodeit.hrbank.demo.domain.employee.controller;

import discodeit.hrbank.demo.domain.employee.dto.EmployeeCreateRequestDto;
import discodeit.hrbank.demo.domain.employee.dto.EmployeeResponseDto;
import discodeit.hrbank.demo.domain.employee.dto.EmployeeUpdateRequestDto;
import discodeit.hrbank.demo.domain.employee.service.EmployeeService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/employees")
public class EmployeeController {

    private final EmployeeService employeeService;

    @PostMapping
    public ResponseEntity<EmployeeResponseDto> createEmployee(@RequestBody EmployeeCreateRequestDto employeeCreateRequestDto){
        EmployeeResponseDto employee = employeeService.create(employeeCreateRequestDto, null);
        return ResponseEntity.ok(employee);
    }

    @GetMapping("/{id}")
    public ResponseEntity<EmployeeResponseDto> findEmployee(@PathVariable Long id){
        EmployeeResponseDto employee = employeeService.findById(id);
        return ResponseEntity.ok(employee);
    }

    @PatchMapping("/{id}")
    public ResponseEntity<EmployeeResponseDto> updatedEmployee(@PathVariable Long id, @RequestBody EmployeeUpdateRequestDto employeeUpdateRequestDto){
        EmployeeResponseDto employee = employeeService.update(id, employeeUpdateRequestDto, null);
        return ResponseEntity.ok(employee);
    }

}
