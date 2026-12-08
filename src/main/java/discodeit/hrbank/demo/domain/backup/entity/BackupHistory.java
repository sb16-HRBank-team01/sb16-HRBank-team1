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
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;

    @Column(length = 100, nullable = false)
    String worker;

    @Column(nullable = false)
    Instant startedAt;

    @Column
    Instant finishedAt;

    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    BackupHistoryStatus status;

    // File의 외래키 설정 예정
    @Column
    Long fileId;

    public BackupHistory(String worker, Instant startedAt, BackupHistoryStatus status) {
        this.worker = worker;
        this.startedAt = startedAt;
        this.status = status;
    }
}
