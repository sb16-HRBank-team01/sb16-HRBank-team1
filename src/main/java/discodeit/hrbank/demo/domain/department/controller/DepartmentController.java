package discodeit.hrbank.demo.domain.department.controller;

import discodeit.hrbank.demo.domain.department.dto.DepartmentCreateRequestDto;
import discodeit.hrbank.demo.domain.department.dto.DepartmentResponseDto;
import discodeit.hrbank.demo.domain.department.dto.DepartmentUpdateRequestDto;
import discodeit.hrbank.demo.domain.department.service.DepartmentService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/departments")
@RequiredArgsConstructor
public class DepartmentController {

    private final DepartmentService departmentService;

    @PostMapping
    public ResponseEntity<DepartmentResponseDto> create(
            @RequestBody DepartmentCreateRequestDto request
    ) {
        DepartmentResponseDto response =
                departmentService.create(request);

        return ResponseEntity.ok(response);
    }

    @PatchMapping("/{id}")
    public ResponseEntity<DepartmentResponseDto> update(
            @PathVariable("id") Long id,
            @RequestBody DepartmentUpdateRequestDto request
    ) {
        DepartmentResponseDto response =
                departmentService.update(id, request);

        return ResponseEntity.ok(response);
    }
}