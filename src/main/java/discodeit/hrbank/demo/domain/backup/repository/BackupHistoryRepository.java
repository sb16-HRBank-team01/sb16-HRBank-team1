package discodeit.hrbank.demo.domain.backup.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

import discodeit.hrbank.demo.domain.backup.entity.BackupHistory;
import discodeit.hrbank.demo.domain.backup.entity.BackupHistoryStatus;

public interface BackupHistoryRepository extends JpaRepository<BackupHistory, Long>, BackupHistoryQueryRepository {
    Optional<BackupHistory> findTopByStatusOrderByEndedAtDesc(BackupHistoryStatus status);

    boolean existsByStatus(BackupHistoryStatus status);

    Optional<BackupHistory> findTopByStatusOrderByStartedAtDescIdDesc(BackupHistoryStatus status);

    Optional<BackupHistory> findTopByStatusAndEndedAtIsNotNullOrderByEndedAtDescIdDesc(BackupHistoryStatus status);
}