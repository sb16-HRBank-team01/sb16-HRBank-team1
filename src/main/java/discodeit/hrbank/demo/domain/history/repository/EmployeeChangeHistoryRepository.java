package discodeit.hrbank.demo.domain.history.repository;

import discodeit.hrbank.demo.domain.history.entity.EmployeeChangeHistory;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EmployeeChangeHistoryRepository  extends JpaRepository<EmployeeChangeHistory, Long> {
}
