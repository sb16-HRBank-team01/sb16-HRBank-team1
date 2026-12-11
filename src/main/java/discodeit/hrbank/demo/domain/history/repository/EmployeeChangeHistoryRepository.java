package discodeit.hrbank.demo.domain.history.repository;

import discodeit.hrbank.demo.domain.history.entity.EmployeeChangeHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import java.time.Instant;

public interface EmployeeChangeHistoryRepository  extends JpaRepository<EmployeeChangeHistory, Long>, EmployeeChangeHistoryQueryRepository {
    Optional<EmployeeChangeHistory> findTopByOrderByCreatedAtDesc();
    long countByCreatedAtBetween(Instant fromDate, Instant toDate);
}
