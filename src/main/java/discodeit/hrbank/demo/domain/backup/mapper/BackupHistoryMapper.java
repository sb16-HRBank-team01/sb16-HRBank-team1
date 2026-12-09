package discodeit.hrbank.demo.domain.backup.mapper;

import discodeit.hrbank.demo.domain.backup.dto.BackupDto;
import discodeit.hrbank.demo.domain.backup.entity.BackupHistory;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface BackupHistoryMapper {
    @Mapping(target = "status", expression = "java(backupHistory.getStatus().getLabel())")
    BackupDto toBackupDto(BackupHistory backupHistory);
}