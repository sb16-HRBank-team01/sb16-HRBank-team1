package discodeit.hrbank.demo.domain.history.repository;

import discodeit.hrbank.demo.domain.history.entity.EmployeeChangeHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface EmployeeChangeHistoryRepository extends JpaRepository<EmployeeChangeHistory, Long> {
    Optional<EmployeeChangeHistory> findTopByOrderByCreatedAtDesc();
}
