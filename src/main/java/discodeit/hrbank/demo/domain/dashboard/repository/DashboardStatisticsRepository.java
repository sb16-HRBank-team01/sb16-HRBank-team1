package discodeit.hrbank.demo.domain.dashboard.repository;

import discodeit.hrbank.demo.domain.dashboard.dto.EmployeeStatistics;
import discodeit.hrbank.demo.domain.dashboard.entity.DashboardStatistics;
import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface DashboardStatisticsRepository extends JpaRepository<DashboardStatistics, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from DashboardStatistics s where s.statisticsDate = :date")
    Optional<DashboardStatistics> findForUpdate(LocalDate date);

    @Modifying
    @Query(value = """
            INSERT INTO dashboard_statistics
                (statistics_date, total_employees, active_employees, resigned_employees, created_at, updated_at)
            VALUES (:date, 0, 0, 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
            ON CONFLICT DO NOTHING
            """, nativeQuery = true)
    void ensureDailyRow(LocalDate date);

    @Query("""
            select new discodeit.hrbank.demo.domain.dashboard.dto.EmployeeStatistics(
                count(e), count(case when e.status = ACTIVE then 1 end),
                count(case when e.status = RESIGNED then 1 end))
            from Employee e where e.hireDate <= :date
            """)
    EmployeeStatistics aggregateCurrentEmployees(LocalDate date);

    @Modifying(flushAutomatically = true)
    @Query("""
            UPDATE DashboardStatistics s
            SET s.totalEmployees = s.totalEmployees + :delta,
                s.activeEmployees = s.activeEmployees + :activeDelta,
                s.resignedEmployees = s.resignedEmployees + :resignedDelta,
                s.updatedAt = :now
            WHERE s.statisticsDate >= :start AND s.statisticsDate < :endExclusive
            """)
    void adjustEmployeeCounts(LocalDate start, LocalDate endExclusive, long delta, long activeDelta,
                              long resignedDelta, Instant now);

    Optional<DashboardStatistics> findByStatisticsDate(LocalDate statisticsDate);

    List<DashboardStatistics> findByStatisticsDateBeforeOrderByStatisticsDateAsc(LocalDate date);

    List<DashboardStatistics> findByStatisticsDateBetweenOrderByStatisticsDateAsc(
            LocalDate startDate, LocalDate endDate);
}
