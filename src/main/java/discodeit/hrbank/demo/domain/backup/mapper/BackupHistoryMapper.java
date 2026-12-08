package discodeit.hrbank.demo.domain.backup.mapper;

import discodeit.hrbank.demo.domain.backup.dto.BackupHistoryDto;
import discodeit.hrbank.demo.domain.backup.entity.BackupHistory;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface BackupHistoryMapper {
    @Mapping(target = "startedAtFrom", source = "startedAt")
    @Mapping(target = "startedAtTo", source = "finishedAt")
    @Mapping(target = "status", expression = "java(backupHistory.getStatus().getLabel())")
    BackupHistoryDto toDto(BackupHistory backupHistory);
}
