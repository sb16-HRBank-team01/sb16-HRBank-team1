package discodeit.hrbank.demo.domain.history.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import discodeit.hrbank.demo.domain.history.entity.EmployeeChangeHistory;

public interface EmployeeChangeHistoryRepository extends JpaRepository<EmployeeChangeHistory, Long>, EmployeeChangeHistoryQueryRepository {

    Optional<EmployeeChangeHistory> findTopByOrderByCreatedAtDesc();

    long countByCreatedAtBetween(Instant fromDate, Instant toDate);

    // 과거 직원 상태 복원을 위한 변경 이력 조회
    @Query("""
            SELECT DISTINCT h
            FROM EmployeeChangeHistory h
            LEFT JOIN FETCH h.diffLogs
            WHERE h.createdAt >= :cutoff
            ORDER BY h.createdAt DESC, h.id DESC
            """)
    List<EmployeeChangeHistory> findHistoriesForRestoration(
            @Param("cutoff") Instant cutoff
    );

    @Query("""
        SELECT h
        FROM EmployeeChangeHistory h
        LEFT JOIN FETCH h.diffLogs
        WHERE h.id = :id
        """)
    Optional<EmployeeChangeHistory> findWithDiffLogsById(@Param("id") Long id);
}
