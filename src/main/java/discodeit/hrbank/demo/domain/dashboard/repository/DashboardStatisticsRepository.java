package discodeit.hrbank.demo.domain.dashboard.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import discodeit.hrbank.demo.domain.dashboard.entity.DashboardStatistics;

public interface DashboardStatisticsRepository extends JpaRepository<DashboardStatistics, Long> {

    Optional<DashboardStatistics> findByStatisticsDate(
            LocalDate statisticsDate);

    List<DashboardStatistics> findByStatisticsDateBetweenOrderByStatisticsDateAsc(
            LocalDate startDate, LocalDate endDate);
}
