package discodeit.hrbank.demo.domain.history.repository;

import org.hibernate.jpa.HibernateHints;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.QueryHints;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;
import java.util.stream.Stream;

import discodeit.hrbank.demo.domain.history.entity.EmployeeChangeHistory;
import discodeit.hrbank.demo.domain.history.repository.projection.EmployeeHistoryProjection;
import jakarta.persistence.QueryHint;

public interface EmployeeChangeHistoryRepository extends JpaRepository<EmployeeChangeHistory, Long>, EmployeeChangeHistoryQueryRepository {

    Optional<EmployeeChangeHistory> findTopByOrderByCreatedAtDesc();

    long countByCreatedAtBetween(Instant fromDate, Instant toDate);

    // 생성·삭제는 상세가 없어도 직원의 존재 여부를 복원하는 데 필요하다.
    @QueryHints(@QueryHint(name = HibernateHints.HINT_FETCH_SIZE, value = "500"))
    @Query("""
            SELECT new discodeit.hrbank.demo.domain.history.repository.projection.EmployeeHistoryProjection(
                h.id, h.employeeNumber, h.type, h.createdAt,
                hire.id, hire.beforeValue, statusDiff.id, statusDiff.beforeValue
            )
            FROM EmployeeChangeHistory h
            LEFT JOIN h.diffLogs hire ON hire.propertyName = 'hireDate'
            LEFT JOIN h.diffLogs statusDiff ON statusDiff.propertyName = 'status'
            WHERE h.createdAt >= :cutoff
              AND (h.type <> discodeit.hrbank.demo.domain.history.entity.ChangeType.UPDATED
                   OR hire.id IS NOT NULL OR statusDiff.id IS NOT NULL)
            ORDER BY h.createdAt DESC, h.id DESC
            """)
    Stream<EmployeeHistoryProjection> findHistoriesForRestoration(
            @Param("cutoff") Instant cutoff
    );
}
