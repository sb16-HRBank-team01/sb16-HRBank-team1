package discodeit.hrbank.demo.domain.backup.mapper;

import discodeit.hrbank.demo.domain.backup.dto.BackupDto;
import discodeit.hrbank.demo.domain.backup.dto.BackupHistoryDto;
import discodeit.hrbank.demo.domain.backup.entity.BackupHistory;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface BackupHistoryMapper {
    @Mapping(target = "startedAtFrom", source = "startedAt")
    @Mapping(target = "startedAtTo", source = "endedAt")
    @Mapping(target = "status", expression = "java(backupHistory.getStatus().getLabel())")
    BackupHistoryDto toDto(BackupHistory backupHistory);

    BackupDto toBackupDto(BackupHistory backupHistory);
}