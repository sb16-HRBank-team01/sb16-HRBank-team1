package discodeit.hrbank.demo.domain.history.mapper;

import discodeit.hrbank.demo.domain.employee.entity.Employee;
import discodeit.hrbank.demo.domain.history.dto.ChangeLogDetailResponseDto;
import discodeit.hrbank.demo.domain.history.dto.ChangeLogResponseDto;
import discodeit.hrbank.demo.domain.history.dto.DiffResponseDto;
import discodeit.hrbank.demo.domain.history.entity.DiffLog;
import discodeit.hrbank.demo.domain.history.entity.EmployeeChangeHistory;
import discodeit.hrbank.demo.domain.history.service.EmployeeSnapshot;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(componentModel = "spring")
public interface HistoryMapper {

    @Mapping(source = "department.name", target = "departmentName")
    @Mapping(source = "profileImage.id", target = "profileImageId")
    EmployeeSnapshot toSnapshot(Employee employee);

    @Mapping(source = "beforeValue", target = "before")
    @Mapping(source = "afterValue", target = "after")
    DiffResponseDto toDiffResponseDto(DiffLog diffLog);


    List<DiffResponseDto> toDiffResponseDtoList(List<DiffLog> diffLogs);

    @Mapping(source = "createdAt", target = "at")
    ChangeLogResponseDto toResponseDto(EmployeeChangeHistory history);

    @Mapping(source = "createdAt", target = "at")
    @Mapping(source = "diffLogs", target = "diffs")
    ChangeLogDetailResponseDto toDetailResponseDto(EmployeeChangeHistory history);
} // EmployeeChangeHistory에 employeeName,profileImageId가 직접 포함되어서
  // 외부에서 파라미터를 받지않고 엔티티 하나로 ChangeLogEdtailDto 바로 변환
