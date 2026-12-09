package discodeit.hrbank.demo.domain.backup.repository;

import discodeit.hrbank.demo.domain.backup.dto.BackupHistorySearchRequestDto;
import discodeit.hrbank.demo.domain.backup.entity.BackupHistory;

import java.util.List;

public interface BackupHistoryQueryRepository {

    List<BackupHistory> findBySearchCondition(
            BackupHistorySearchRequestDto request
    );

    long countBySearchCondition(
            BackupHistorySearchRequestDto request
    );
}