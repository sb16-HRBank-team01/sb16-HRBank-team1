package discodeit.hrbank.demo.domain.employee.mapper;

import discodeit.hrbank.demo.domain.employee.dto.EmployeeResponseDto;
import discodeit.hrbank.demo.domain.employee.entity.Employee;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.springframework.stereotype.Component;

@Mapper(componentModel = "spring")
public interface EmployeeMapper {
    @Mapping(source = "department.id",   target = "departmentId")    // employee.getDepartment().getId()
    @Mapping(source = "department.name", target = "departmentName")  // employee.getDepartment().getName()
    @Mapping(source = "profileImage.id", target = "profileImageId")  // employee.getProfileImage().getId()
    EmployeeResponseDto toDto(Employee employee);
}
