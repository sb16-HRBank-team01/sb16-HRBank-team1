package discodeit.hrbank.demo.domain.backup.mapper;

import discodeit.hrbank.demo.domain.backup.dto.BackupResponseDto;
import discodeit.hrbank.demo.domain.backup.entity.BackupHistory;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface BackupHistoryMapper {
    BackupResponseDto toBackupDto(BackupHistory backupHistory);
}