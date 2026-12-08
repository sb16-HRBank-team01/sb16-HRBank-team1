package discodeit.hrbank.demo.domain.backup.repository;

import discodeit.hrbank.demo.domain.backup.entity.BackupHistory;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BackupHistoryRepository extends JpaRepository<BackupHistory, Long> {
}
