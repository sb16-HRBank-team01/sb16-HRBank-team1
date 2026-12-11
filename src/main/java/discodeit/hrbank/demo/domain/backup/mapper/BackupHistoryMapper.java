package discodeit.hrbank.demo.domain.backup.mapper;

import org.mapstruct.Mapper;

import discodeit.hrbank.demo.domain.backup.dto.BackupResponseDto;
import discodeit.hrbank.demo.domain.backup.entity.BackupHistory;

@Mapper(componentModel = "spring")
public interface BackupHistoryMapper {
    BackupResponseDto toBackupDto(BackupHistory backupHistory);
}