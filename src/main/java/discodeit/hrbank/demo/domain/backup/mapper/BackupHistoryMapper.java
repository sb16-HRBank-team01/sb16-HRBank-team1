package discodeit.hrbank.demo.domain.backup.mapper;

import org.mapstruct.Mapper;

import discodeit.hrbank.demo.domain.backup.dto.BackupResponseDto;
import discodeit.hrbank.demo.domain.backup.entity.BackupHistory;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface BackupHistoryMapper {
    @Mapping(target = "fileId", source = "file.id")
    BackupResponseDto toBackupDto(BackupHistory backupHistory);
}