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

    @Mapping(source = "history.id", target = "id")
    @Mapping(source = "history.type", target = "type")
    @Mapping(source = "history.employeeNumber", target = "employeeNumber")
    @Mapping(source = "history.memo", target = "memo")
    @Mapping(source = "history.ipAddress", target = "ipAddress")
    @Mapping(source = "history.createdAt", target = "at")
    @Mapping(source = "history.diffLogs", target = "diffs")
    ChangeLogDetailDto toDetailDto(
            EmployeeChangeHistory history,
            String employeeName,
            Long profileImageId
    );
}
