package discodeit.hrbank.demo.domain.backup.dto;

import java.util.List;

public record CursorPageResponseBackupDto(
        List<BackupDto> content,
        String nextCursor,
        Long nextIdAfter,
        int size,
        long totalElements,
        boolean hasNext
) {
}