package discodeit.hrbank.demo.domain.department.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import discodeit.hrbank.demo.domain.department.controller.api.DepartmentApi;
import discodeit.hrbank.demo.domain.department.dto.DepartmentCreateRequestDto;
import discodeit.hrbank.demo.domain.department.dto.DepartmentResponseDto;
import discodeit.hrbank.demo.domain.department.dto.DepartmentUpdateRequestDto;
import discodeit.hrbank.demo.domain.department.service.DepartmentService;
import discodeit.hrbank.demo.domain.global.dto.CursorPageResponseDto;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/departments")
@RequiredArgsConstructor
public class DepartmentController implements DepartmentApi {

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

    @Override
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(
            @PathVariable("id") Long id
    ) {
        departmentService.delete(id);

        return ResponseEntity.noContent().build();
    }

    @Override
    @GetMapping
    public ResponseEntity<CursorPageResponseDto<DepartmentResponseDto>> findAll(
            @RequestParam(name = "nameOrDescription", required = false)
            String nameOrDescription,

            @RequestParam(name = "sortField", required = false)
            String sortField,

            @RequestParam(name = "sortDirection", required = false)
            String sortDirection,

            @RequestParam(name = "cursor", required = false)
            String cursor,

            @RequestParam(name = "idAfter", required = false)
            Long idAfter,

            @RequestParam(name = "size", required = false)
            Integer size
    ) {
        CursorPageResponseDto<DepartmentResponseDto> response =
                departmentService.findAll(
                        nameOrDescription,
                        sortField,
                        sortDirection,
                        cursor,
                        idAfter,
                        size
                );

        return ResponseEntity.ok(response);
    }
}