package discodeit.hrbank.demo.domain.backup.entity;

import lombok.Getter;

@Getter
public enum BackupHistoryStatus {
    IN_PROGRESS("진행중"),
    COMPLETED("완료"),
    SKIPPED("건너뜀"),
    FAILED("실패");

    private final String label;

    BackupHistoryStatus(String label) {
        this.label = label;
    }
}
