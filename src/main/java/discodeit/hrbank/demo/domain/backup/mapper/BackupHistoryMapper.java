package discodeit.hrbank.demo.domain.backup.mapper;

import discodeit.hrbank.demo.domain.backup.dto.BackupResponseDto;
import discodeit.hrbank.demo.domain.backup.entity.BackupHistory;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface BackupHistoryMapper {

    @Mapping(source = "file.id", target = "fileId")
    BackupResponseDto toBackupDto(BackupHistory backupHistory);
}