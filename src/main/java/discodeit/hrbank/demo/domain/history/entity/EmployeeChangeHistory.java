package discodeit.hrbank.demo.domain.history.entity;

import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(
        name = "employee_change_histories",
        indexes = {
                @Index(name = "idx_history_created_at", columnList = "created_at"),
                @Index(name = "idx_history_employee_number", columnList = "employee_number"),
                @Index(name = "idx_history_type_created_at", columnList = "type, created_at")
        })//조회를 위한 인덱스
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@EntityListeners(AuditingEntityListener.class)
public class EmployeeChangeHistory {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ChangeType type;

    @Column(name = "employee_number", nullable = false, length = 100)
    private String employeeNumber;

    @Column(name = "employee_name", nullable = false, length = 100)
    private String employeeName;       //직원 삭제 후에도 이력조회 가능하게

    @Column(name = "profile_image_id") //직원 삭제 후에도 이력조회 가능하게
    private Long profileImageId;

    @Column(length = 100)
    private String memo;

    @Column(name = "ip_address", nullable = false, length = 45)
    private String ipAddress;

    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @OneToMany(mappedBy = "changeHistory", cascade = CascadeType.ALL, orphanRemoval = true)
    private final List<DiffLog> diffLogs = new ArrayList<>();

    public EmployeeChangeHistory(
            ChangeType type,
            String employeeNumber,
            String employeeName,
            Long profileImageId,
            String memo,
            String ipAddress
    ) {
        this.type = type;
        this.employeeNumber = employeeNumber;
        this.employeeName = employeeName;
        this.profileImageId = profileImageId;
        this.memo = memo;
        this.ipAddress = ipAddress;
    }

    public static EmployeeChangeHistory of(
            ChangeType type,
            String employeeNumber,
            String employeeName,
            Long profileImageId,
            String memo,
            String ipAddress,
            List<DiffLog> diffs
    ) {
        EmployeeChangeHistory history = new EmployeeChangeHistory(
                type, employeeNumber, employeeName, profileImageId, memo, ipAddress
        );
        if (diffs != null) {
            diffs.forEach(history::addDiffLog);
        }
        return history;
    }

    public void addDiffLog(DiffLog diffLog) {
        this.diffLogs.add(diffLog);
        diffLog.assignChangeHistory(this);
    }
}
