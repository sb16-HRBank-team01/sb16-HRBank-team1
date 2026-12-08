package discodeit.hrbank.demo.domain.history.entity;

import jakarta.persistence.*;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "employee_change_histories")
@Getter
@NoArgsConstructor
@EntityListeners(AuditingEntityListener.class)
public class EmployeeChangeHistory {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false ,length = 20)
    private ChangeType type;

    @Column(name="employee_number",nullable = false, length = 100)
    private String employeeNumber;

    @Column(length =100)
    private String memo;

    @Column(name="ip_address", nullable = false, length = 45)
    private String ipAddress;

    @CreatedDate
    @Column(name = "created_at", nullable = false,updatable = false)
    private Instant createdAt;

    @OneToMany(mappedBy = "changeHistory", cascade = CascadeType.ALL,orphanRemoval = true)
    private List<DiffLog> diffLogs = new ArrayList<>();

    @Builder
    public EmployeeChangeHistory(ChangeType type, String employeeNumber, String memo, String ipAddress){
        this.type = type;
        this.employeeNumber = employeeNumber;
        this.memo = memo;
        this.ipAddress = ipAddress;
    }
    public void addDiffLog(DiffLog diffLog) {
        this.diffLogs.add(diffLog);
        diffLog.assignChangeHistory(this);
    }
}
