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

    public BackupHistoryDto createBackup() {
        BackupHistory backupHistory = new BackupHistory("0.0.0.0", Instant.now(), BackupHistoryStatus.IN_PROGRESS);
        return this.backupHistoryMapper.toDto(this.backupHistoryRepository.save(backupHistory));
    }
}
