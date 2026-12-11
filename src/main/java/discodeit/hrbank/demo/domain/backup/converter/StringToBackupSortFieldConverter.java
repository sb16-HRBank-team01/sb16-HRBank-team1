package discodeit.hrbank.demo.domain.backup.converter;

import org.springframework.core.convert.converter.Converter;
import org.springframework.stereotype.Component;

import discodeit.hrbank.demo.domain.backup.dto.BackupHistorySearchRequestDto;

@Component
public class StringToBackupSortFieldConverter implements Converter<String, BackupHistorySearchRequestDto.SortField> {

    @Override
    public BackupHistorySearchRequestDto.SortField convert(String source) {
        if (source == null || source.isBlank()) {
            return null;
        }
        return BackupHistorySearchRequestDto.SortField.fromFieldName(source);
    }
}