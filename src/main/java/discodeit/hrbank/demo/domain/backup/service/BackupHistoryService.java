package discodeit.hrbank.demo.domain.backup.service;

import discodeit.hrbank.demo.domain.backup.dto.BackupHistoryDto;
import discodeit.hrbank.demo.domain.backup.entity.BackupHistory;
import discodeit.hrbank.demo.domain.backup.entity.BackupHistoryStatus;
import discodeit.hrbank.demo.domain.backup.mapper.BackupHistoryMapper;
import discodeit.hrbank.demo.domain.backup.repository.BackupHistoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
@Transactional
@RequiredArgsConstructor
public class BackupHistoryService {
    private final BackupHistoryRepository backupHistoryRepository;
    private final BackupHistoryMapper backupHistoryMapper;

    public BackupHistoryDto createBackup(String remoteAddr) {
        BackupHistory lastBackupHistory =
                this.backupHistoryRepository.findTopByStatusAndWorkerOrderByEndedAtDesc(
                        BackupHistoryStatus.COMPLETED,
                        "system"
                ).orElse(null);
        Instant lastCompletedAt = lastBackupHistory != null ? lastBackupHistory.getEndedAt() : null;

        // TODO: 직원 레포지토리에서 가장 최근 수정 시각 얻기
        Instant empLatestUpdatedAt = Instant.now();

        // 백업 건너뜀
        if (lastCompletedAt != null && lastCompletedAt.isAfter(empLatestUpdatedAt)) {
            BackupHistory backupHistory = new BackupHistory("system", Instant.now(), BackupHistoryStatus.SKIPPED);
            return this.backupHistoryMapper.toDto(this.backupHistoryRepository.save(backupHistory));
        }

        BackupHistory backupHistory = new BackupHistory(remoteAddr, Instant.now(), BackupHistoryStatus.IN_PROGRESS);
        return this.backupHistoryMapper.toDto(this.backupHistoryRepository.save(backupHistory));
    }
}
