package discodeit.hrbank.demo.domain.employee.controller;

import discodeit.hrbank.demo.domain.employee.dto.EmployeeCreateRequestDto;
import discodeit.hrbank.demo.domain.employee.dto.EmployeeResponseDto;
import discodeit.hrbank.demo.domain.employee.service.EmployeeService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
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
        return ResponseEntity.status(HttpStatus.CREATED).body(employee);
    }

    @GetMapping("/{id}")
    public ResponseEntity<EmployeeResponseDto> findEmployee(@PathVariable Long id){
        EmployeeResponseDto employee = employeeService.findById(id);
        return ResponseEntity.ok(employee);
    }

}
