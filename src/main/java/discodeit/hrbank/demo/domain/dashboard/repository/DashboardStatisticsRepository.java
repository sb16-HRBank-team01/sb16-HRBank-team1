package discodeit.hrbank.demo.domain.dashboard.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import discodeit.hrbank.demo.domain.dashboard.entity.DashboardStatistics;

public interface DashboardStatisticsRepository extends JpaRepository<DashboardStatistics, Long> {

    @Modifying(flushAutomatically = true)
    @Query("""
            UPDATE DashboardStatistics s
            SET s.totalEmployees = s.totalEmployees + :delta,
                s.activeEmployees = s.activeEmployees + :activeDelta,
                s.resignedEmployees = s.resignedEmployees + :resignedDelta,
                s.updatedAt = :now
            WHERE s.statisticsDate >= :start AND s.statisticsDate < :endExclusive
            """)
    void adjustEmployeeCounts(LocalDate start, LocalDate endExclusive,
                              long delta, long activeDelta, long resignedDelta, Instant now);

    Optional<DashboardStatistics> findByStatisticsDate(
            LocalDate statisticsDate);

    List<DashboardStatistics> findByStatisticsDateBetweenOrderByStatisticsDateAsc(
            LocalDate startDate, LocalDate endDate);
}
