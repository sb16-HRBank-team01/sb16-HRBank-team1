package discodeit.hrbank.demo.domain.backup.entity;

import discodeit.hrbank.demo.domain.file.entity.BinaryContent;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Table(name = "backup_histories")
@Entity
@Getter
@NoArgsConstructor
public class BackupHistory {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(length = 100, nullable = false)
    private String worker;

    @Column(nullable = false)
    private Instant startedAt;

    @Column
    private Instant endedAt;

    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    private BackupHistoryStatus status;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "file_id")
    private BinaryContent file;

    public BackupHistory(String worker, Instant startedAt, Instant endedAt,
                         BackupHistoryStatus status) {
        this.worker = worker;
        this.startedAt = startedAt;
        this.endedAt = endedAt;
        this.status = status;
    }

    public BackupHistory update(BackupHistoryStatus status, Instant endedAt, BinaryContent file) {
        this.status = status;
        this.endedAt = endedAt;
        this.file = file;
        return this;
    }
}
