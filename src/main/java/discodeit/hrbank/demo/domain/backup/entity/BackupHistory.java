package discodeit.hrbank.demo.domain.backup.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;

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

    // File의 외래키 설정 예정
    @Column
    private Long fileId;

    public BackupHistory(String worker, Instant startedAt, Instant endedAt, BackupHistoryStatus status) {
        this.worker = worker;
        this.startedAt = startedAt;
        this.endedAt = endedAt;
        this.status = status;
    }

    public BackupHistory update(BackupHistoryStatus status, Instant endedAt, Long fileId) {
        this.status = status;
        this.endedAt = endedAt;
        this.fileId = fileId;
        return this;
    }
}
