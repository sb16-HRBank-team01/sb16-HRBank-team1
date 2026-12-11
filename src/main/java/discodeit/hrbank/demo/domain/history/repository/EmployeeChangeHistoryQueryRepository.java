package discodeit.hrbank.demo.domain.history.repository;

import discodeit.hrbank.demo.domain.history.dto.ChangeLogSearchRequestDto;
import discodeit.hrbank.demo.domain.history.entity.EmployeeChangeHistory;

import java.util.List;

public interface EmployeeChangeHistoryQueryRepository {
    List<EmployeeChangeHistory> findBySearchCondition(ChangeLogSearchRequestDto request);
    long countBySearchCondition(ChangeLogSearchRequestDto request);
}
