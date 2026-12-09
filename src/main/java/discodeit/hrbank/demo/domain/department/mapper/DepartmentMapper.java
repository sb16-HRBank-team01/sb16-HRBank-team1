package discodeit.hrbank.demo.domain.department.mapper;

import discodeit.hrbank.demo.domain.department.dto.DepartmentResponseDto;
import discodeit.hrbank.demo.domain.department.entity.Department;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface DepartmentMapper {

    @Mapping(target = "employeeCount", source = "employeeCount")
    DepartmentResponseDto toDto(
            Department department,
            Long employeeCount
    );
}