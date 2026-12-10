package discodeit.hrbank.demo.domain.backup.repository;

import discodeit.hrbank.demo.domain.backup.entity.BackupHistory;
import discodeit.hrbank.demo.domain.backup.entity.BackupHistoryStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface BackupHistoryRepository extends JpaRepository<BackupHistory, Long>, BackupHistoryQueryRepository {

    Optional<BackupHistory> findTopByStatusAndWorkerOrderByEndedAtDesc(
            BackupHistoryStatus status,
            String worker
    );

    boolean existsByStatus(BackupHistoryStatus status);

    Optional<BackupHistory> findTopByStatusOrderByStartedAtDescIdDesc(
            BackupHistoryStatus status
    );

    Optional<BackupHistory> findTopByStatusAndEndedAtIsNotNullOrderByEndedAtDescIdDesc(
            BackupHistoryStatus status
    );
}