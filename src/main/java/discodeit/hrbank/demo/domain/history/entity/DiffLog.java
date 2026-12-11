package discodeit.hrbank.demo.domain.history.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "diff_log")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class DiffLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ch_id", nullable = false)
    private EmployeeChangeHistory changeHistory;

    @Column(name = "property_name", nullable = false, length = 100)
    private String propertyName;

    @Column(name = "before_value", length = 255)
    private String beforeValue;

    @Column(name = "after_value", length = 255)
    private String afterValue;

    @Builder
    public DiffLog(String propertyName, String beforeValue, String afterValue) {
        this.propertyName = propertyName;
        this.beforeValue = beforeValue;
        this.afterValue = afterValue;
    }

    public void assignChangeHistory(EmployeeChangeHistory changeHistory) {
        this.changeHistory = changeHistory;
    }
}
