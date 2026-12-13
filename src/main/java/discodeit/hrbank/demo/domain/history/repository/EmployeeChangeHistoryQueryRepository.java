package discodeit.hrbank.demo.domain.history.repository;

import java.util.List;

import discodeit.hrbank.demo.domain.history.dto.ChangeLogSearchRequestDto;
import discodeit.hrbank.demo.domain.history.entity.EmployeeChangeHistory;

public interface EmployeeChangeHistoryQueryRepository {
    List<EmployeeChangeHistory> findBySearchCondition(ChangeLogSearchRequestDto request);

    long countBySearchCondition(ChangeLogSearchRequestDto request);
}
