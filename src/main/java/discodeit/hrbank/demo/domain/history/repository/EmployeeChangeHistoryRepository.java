package discodeit.hrbank.demo.domain.history.repository;

import discodeit.hrbank.demo.domain.history.entity.EmployeeChangeHistory;
import discodeit.hrbank.demo.domain.history.repository.projection.EmployeeHistoryProjection;
import jakarta.persistence.QueryHint;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import org.hibernate.jpa.HibernateHints;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.QueryHints;
import org.springframework.data.repository.query.Param;

public interface EmployeeChangeHistoryRepository
        extends JpaRepository<EmployeeChangeHistory, Long>, EmployeeChangeHistoryQueryRepository {

    Optional<EmployeeChangeHistory> findTopByOrderByCreatedAtDesc();

    @Query("""
            SELECT h.createdAt AS changedAt, d.beforeValue AS beforeStatus
            FROM EmployeeChangeHistory h JOIN h.diffLogs d
            WHERE h.employeeNumber = :number AND h.createdAt >= :start
              AND h.type = discodeit.hrbank.demo.domain.history.entity.ChangeType.UPDATED
              AND d.propertyName = 'status'
            ORDER BY h.createdAt DESC, h.id DESC
            """)
    List<StatusChange> findStatusChanges(String number, Instant start);

    long countByCreatedAtBetween(Instant fromDate, Instant toDate);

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
            ORDER BY h.employeeNumber ASC, h.createdAt DESC, h.id DESC
            """)
    Stream<EmployeeHistoryProjection> findHistoriesForRestoration(@Param("cutoff") Instant cutoff);

    @Query("""
            SELECT h
            FROM EmployeeChangeHistory h
            LEFT JOIN FETCH h.diffLogs
            WHERE h.id = :id
            """)
    Optional<EmployeeChangeHistory> findWithDiffLogsById(@Param("id") Long id);

    interface StatusChange {
        Instant getChangedAt();

        String getBeforeStatus();
    }
}
