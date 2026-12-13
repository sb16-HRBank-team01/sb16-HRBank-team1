package discodeit.hrbank.demo.domain.dashboard.entity;

import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.Instant;
import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Getter
@NoArgsConstructor
@EntityListeners(AuditingEntityListener.class)
@Table(name = "dashboard_statistics")
public class DashboardStatistics {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long totalEmployees;

    @Column(nullable = false)
    private Long activeEmployees;

    @Column(nullable = false)
    private Long resignedEmployees;

    @Column
    private Long totalDepartments;

    @Column(nullable = false, unique = true)
    private LocalDate statisticsDate;

    @CreatedDate
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @LastModifiedDate
    @Column(nullable = false)
    private Instant updatedAt;

    public DashboardStatistics(
            Long totalEmployees,
            Long activeEmployees,
            Long resignedEmployees,
            Long totalDepartments,
            LocalDate statisticsDate
    ) {
        this.totalEmployees = totalEmployees;
        this.activeEmployees = activeEmployees;
        this.resignedEmployees = resignedEmployees;
        this.totalDepartments = totalDepartments;
        this.statisticsDate = statisticsDate;
    }

    // 기존 통계 데이터 갱신
    public void updateStatistics(
            Long totalEmployees,
            Long activeEmployees,
            Long resignedEmployees,
            Long totalDepartments
    ) {
        this.totalEmployees = totalEmployees;
        this.activeEmployees = activeEmployees;
        this.resignedEmployees = resignedEmployees;
        this.totalDepartments = totalDepartments;
    }
}
