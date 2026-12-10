package discodeit.hrbank.demo.domain.backup.service;

import discodeit.hrbank.demo.domain.backup.dto.BackupResponseDto;
import discodeit.hrbank.demo.domain.backup.dto.BackupHistorySearchRequestDto;
import discodeit.hrbank.demo.domain.backup.dto.CursorPageResponseBackupDto;
import discodeit.hrbank.demo.domain.backup.entity.BackupHistory;
import discodeit.hrbank.demo.domain.backup.entity.BackupHistoryStatus;
import discodeit.hrbank.demo.domain.backup.mapper.BackupHistoryMapper;
import discodeit.hrbank.demo.domain.backup.repository.BackupHistoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.NoSuchElementException;
import java.util.List;

@Service
@Transactional
@RequiredArgsConstructor
public class BackupHistoryService {
    private final BackupHistoryRepository backupHistoryRepository;
    private final BackupHistoryMapper backupHistoryMapper;

    public BackupResponseDto createBackupHistory(String remoteAddr) {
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
            return this.backupHistoryMapper.toBackupDto(this.backupHistoryRepository.save(backupHistory));
        }

        BackupHistory backupHistory = new BackupHistory(
                remoteAddr,
                Instant.now(),
                null,
                BackupHistoryStatus.IN_PROGRESS);
        return this.backupHistoryMapper.toBackupDto(this.backupHistoryRepository.save(backupHistory));
    }

    // TODO: fileId를 백업 파일의 ID로 갱신
    public BackupResponseDto updateToCompleted(Long backupHistoryId, Long fileId) {
        BackupHistory history = backupHistoryRepository.findById(backupHistoryId)
                .orElseThrow(() -> new NoSuchElementException("데이터 백업 이력이 존재하지 않습니다."));
        return this.backupHistoryMapper.toBackupDto(history.update(BackupHistoryStatus.COMPLETED, Instant.now(), fileId));
    }

    // TODO: fileId를 에러 로그 파일의 ID로 갱신
    public void updateToFailed(Long backupHistoryId, Long fileId) {
        BackupHistory history = backupHistoryRepository.findById(backupHistoryId)
                .orElseThrow(() -> new NoSuchElementException("데이터 백업 이력이 존재하지 않습니다."));
        history.update(BackupHistoryStatus.FAILED, Instant.now(), fileId);
    }

    @Transactional(readOnly = true)
    public CursorPageResponseBackupDto findAllBackupHistories(
            BackupHistorySearchRequestDto request
    ) {
        List<BackupHistory> backupHistories =
                backupHistoryRepository.findBySearchCondition(request);

        boolean hasNext =
                backupHistories.size() > request.size();

        // 다음 페이지 확인용으로 추가 조회한 데이터는 응답에서 제외한다.
        List<BackupHistory> pageContent = backupHistories.subList(
                0,
                Math.min(backupHistories.size(), request.size())
        );

        List<BackupResponseDto> content = pageContent.stream()
                .map(backupHistoryMapper::toBackupDto)
                .toList();

        BackupHistory lastBackupHistory = hasNext
                ? pageContent.get(pageContent.size() - 1)
                : null;

        String nextCursor = lastBackupHistory == null
                ? null
                : createNextCursor(
                lastBackupHistory,
                request.sortField()
        );

        Long nextIdAfter = lastBackupHistory == null
                ? null
                : lastBackupHistory.getId();

        long totalElements =
                backupHistoryRepository.countBySearchCondition(request);

        return new CursorPageResponseBackupDto(
                content,
                nextCursor,
                nextIdAfter,
                request.size(),
                totalElements,
                hasNext
        );
    }

    private String createNextCursor(
            BackupHistory backupHistory,
            BackupHistorySearchRequestDto.SortField sortField
    ) {
        return switch (sortField) {
            case STARTED_AT -> backupHistory.getStartedAt().toString();

            case ENDED_AT -> backupHistory.getEndedAt() == null
                    ? BackupHistorySearchRequestDto.NULL_CURSOR
                    : backupHistory.getEndedAt().toString();

            case STATUS -> backupHistory.getStatus().name();
        };
    }

    @Transactional(readOnly = true)
    public BackupResponseDto findLatestBackup(BackupHistoryStatus status) {
        BackupHistorySearchRequestDto.SortField sortField =
                status == BackupHistoryStatus.IN_PROGRESS
                        ? BackupHistorySearchRequestDto.SortField.STARTED_AT
                        : BackupHistorySearchRequestDto.SortField.ENDED_AT;

        BackupHistorySearchRequestDto request =
                new BackupHistorySearchRequestDto(
                        null,
                        status,
                        null,
                        null,
                        null,
                        null,
                        1,
                        sortField,
                        Sort.Direction.DESC
                );

        return backupHistoryRepository.findBySearchCondition(request)
                .stream()
                .filter(history -> status != BackupHistoryStatus.COMPLETED
                        || history.getEndedAt() != null)
                .findFirst()
                .map(backupHistoryMapper::toBackupDto)
                .orElse(null);
    }
}