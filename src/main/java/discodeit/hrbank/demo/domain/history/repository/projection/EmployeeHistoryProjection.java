package discodeit.hrbank.demo.domain.history.repository.projection;

import discodeit.hrbank.demo.domain.history.entity.ChangeType;
import java.time.Instant;

// 상세 ID로 변경 항목이 없는 경우와 변경 전 값이 null인 경우를 구분한다.
public record EmployeeHistoryProjection(Long id, String employeeNumber, ChangeType type,
                                        Instant createdAt, Long hireDateDiffId,
                                        String beforeHireDate, Long statusDiffId,
                                        String beforeStatus) {
}
