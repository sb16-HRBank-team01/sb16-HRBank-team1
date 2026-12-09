package discodeit.hrbank.demo.domain.backup.service;

import discodeit.hrbank.demo.domain.backup.dto.BackupHistoryDto;
import discodeit.hrbank.demo.domain.backup.entity.BackupHistory;
import discodeit.hrbank.demo.domain.backup.entity.BackupHistoryStatus;
import discodeit.hrbank.demo.domain.backup.mapper.BackupHistoryMapper;
import discodeit.hrbank.demo.domain.backup.repository.BackupHistoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.NoSuchElementException;

@Service
@Transactional
@RequiredArgsConstructor
public class BackupHistoryService {
    private final BackupHistoryRepository backupHistoryRepository;
    private final BackupHistoryMapper backupHistoryMapper;

    public BackupHistoryDto createBackupHistory(String remoteAddr) {
        // 이미 진행중인 백업이 있으면 예외 발생
        if (this.backupHistoryRepository.existsByStatus(BackupHistoryStatus.IN_PROGRESS)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "이미 진행 중인 데이터 백업 작업이 존재합니다.");
        }

        BackupHistory lastBackupHistory =
                this.backupHistoryRepository.findTopByStatusAndWorkerOrderByEndedAtDesc(BackupHistoryStatus.COMPLETED, "system")
                        .orElse(null);
        Instant lastCompletedAt = lastBackupHistory != null ? lastBackupHistory.getEndedAt() : null;

        // TODO: 직원 레포지토리에서 가장 최근 수정 시각 얻기
        Instant empLatestUpdatedAt = Instant.now();

        // 백업 건너뜀
        if (lastCompletedAt != null && lastCompletedAt.isAfter(empLatestUpdatedAt)) {
            Instant currentTime = Instant.now();
            BackupHistory backupHistory = new BackupHistory(
                    "system",
                    currentTime,
                    currentTime,
                    BackupHistoryStatus.SKIPPED);
            return this.backupHistoryMapper.toDto(this.backupHistoryRepository.save(backupHistory));
        }

        BackupHistory backupHistory = new BackupHistory(
                remoteAddr,
                Instant.now(),
                null,
                BackupHistoryStatus.IN_PROGRESS);
        return this.backupHistoryMapper.toDto(this.backupHistoryRepository.save(backupHistory));
    }

    // TODO: fileId를 백업 파일의 ID로 갱신
    public BackupHistoryDto updateToCompleted(Long backupHistoryId, Long fileId) {
        BackupHistory history = backupHistoryRepository.findById(backupHistoryId)
                .orElseThrow(() -> new NoSuchElementException("데이터 백업 이력이 존재하지 않습니다."));
        return this.backupHistoryMapper.toDto(history.update(BackupHistoryStatus.COMPLETED, Instant.now(), fileId));
    }

    // TODO: fileId를 에러 로그 파일의 ID로 갱신
    public void updateToFailed(Long backupHistoryId, Long fileId) {
        BackupHistory history = backupHistoryRepository.findById(backupHistoryId)
                .orElseThrow(() -> new NoSuchElementException("데이터 백업 이력이 존재하지 않습니다."));
        history.update(BackupHistoryStatus.FAILED, Instant.now(), fileId);
    }
}
