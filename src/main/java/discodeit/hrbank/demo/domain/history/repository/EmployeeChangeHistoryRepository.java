package discodeit.hrbank.demo.domain.history.repository;

import discodeit.hrbank.demo.domain.history.entity.EmployeeChangeHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;

public interface EmployeeChangeHistoryRepository  extends JpaRepository<EmployeeChangeHistory, Long>, EmployeeChangeHistoryQueryRepository {
    long countByCreatedAtBetween(Instant fromDate, Instant toDate);
}
