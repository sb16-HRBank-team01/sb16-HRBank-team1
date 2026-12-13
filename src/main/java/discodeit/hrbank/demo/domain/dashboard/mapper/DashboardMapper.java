package discodeit.hrbank.demo.domain.dashboard.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import discodeit.hrbank.demo.domain.dashboard.dto.EmployeeDistributionResponseDto;
import discodeit.hrbank.demo.domain.employee.repository.projection.EmployeeDistributionProjection;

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