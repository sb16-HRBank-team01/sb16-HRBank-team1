package discodeit.hrbank.demo.domain.dashboard.mapper;

import discodeit.hrbank.demo.domain.dashboard.dto.EmployeeDistributionResponseDto;
import discodeit.hrbank.demo.domain.employee.repository.projection.EmployeeDistributionProjection;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface DashboardMapper {

    @Mapping(target = "groupKey", source = "distribution.groupKey")
    @Mapping(target = "count", source = "distribution.employeeCount")
    @Mapping(target = "percentage", source = "percentage")
    EmployeeDistributionResponseDto toEmployeeDistributionResponseDto(
            EmployeeDistributionProjection distribution,
            double percentage
    );
}