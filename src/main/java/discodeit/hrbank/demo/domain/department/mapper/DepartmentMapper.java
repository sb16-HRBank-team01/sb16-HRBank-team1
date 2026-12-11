package discodeit.hrbank.demo.domain.department.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import discodeit.hrbank.demo.domain.department.dto.DepartmentResponseDto;
import discodeit.hrbank.demo.domain.department.entity.Department;

@Mapper(componentModel = "spring")
public interface DepartmentMapper {

    @Mapping(target = "employeeCount", source = "employeeCount")
    DepartmentResponseDto toDto(
            Department department,
            Long employeeCount
    );
}