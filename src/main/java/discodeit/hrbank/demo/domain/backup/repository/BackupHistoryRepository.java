package discodeit.hrbank.demo.domain.backup.repository;

import discodeit.hrbank.demo.domain.backup.entity.BackupHistory;
import discodeit.hrbank.demo.domain.backup.entity.BackupHistoryStatus;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BackupHistoryRepository
        extends JpaRepository<BackupHistory, Long>, BackupHistoryQueryRepository {
    Optional<BackupHistory> findTopByStatusOrderByEndedAtDesc(BackupHistoryStatus status);

    boolean existsByStatus(BackupHistoryStatus status);

}