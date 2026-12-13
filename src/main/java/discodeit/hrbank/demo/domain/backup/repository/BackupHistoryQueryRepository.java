package discodeit.hrbank.demo.domain.backup.repository;

import java.util.List;

import discodeit.hrbank.demo.domain.backup.dto.BackupHistorySearchRequestDto;
import discodeit.hrbank.demo.domain.backup.entity.BackupHistory;

public interface BackupHistoryQueryRepository {

    List<BackupHistory> findBySearchCondition(BackupHistorySearchRequestDto request);

    long countBySearchCondition(BackupHistorySearchRequestDto request);
}