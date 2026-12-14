package discodeit.hrbank.demo.domain.department.dto;

import java.time.LocalDate;

public record DepartmentCreateRequestDto(String name, String description,
                                         LocalDate establishedDate) {
}