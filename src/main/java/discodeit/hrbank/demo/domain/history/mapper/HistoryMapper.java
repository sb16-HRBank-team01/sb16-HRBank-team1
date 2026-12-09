package discodeit.hrbank.demo.domain.history.mapper;

import discodeit.hrbank.demo.domain.history.dto.ChangeLogDetailDto;
import discodeit.hrbank.demo.domain.history.dto.ChangeLogDto;
import discodeit.hrbank.demo.domain.history.dto.DiffDto;
import discodeit.hrbank.demo.domain.history.entity.DiffLog;
import discodeit.hrbank.demo.domain.history.entity.EmployeeChangeHistory;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(componentModel = "spring")
public interface HistoryMapper {

    @Mapping(source = "beforeValue", target = "before")
    @Mapping(source = "afterValue", target = "after")
    DiffDto toDiffDto(DiffLog diffLog);

    List<DiffDto> toDiffDtoList(List<DiffLog> diffLogs);

    @Mapping(source = "createdAt", target = "at")
    ChangeLogDto toDto(EmployeeChangeHistory history);

    @Mapping(source = "createdAt", target = "at")
    @Mapping(source = "diffLogs", target = "diffs")
    ChangeLogDetailDto toDetailDto(EmployeeChangeHistory history);
} // EmployeeChangeHistory에 employeeName,profileImageId가 직접 포함되어서
  // 외부에서 파라미터를 받지않고 엔티티 하나로 ChangeLogEdtailDto 바로 변환
