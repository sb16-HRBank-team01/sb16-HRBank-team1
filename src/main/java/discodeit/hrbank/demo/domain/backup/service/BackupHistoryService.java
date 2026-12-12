package discodeit.hrbank.demo.domain.backup.service;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;

import discodeit.hrbank.demo.domain.backup.dto.BackupHistorySearchRequestDto;
import discodeit.hrbank.demo.domain.backup.dto.BackupResponseDto;
import discodeit.hrbank.demo.domain.backup.dto.CursorPageResponseBackupDto;
import discodeit.hrbank.demo.domain.backup.entity.BackupHistory;
import discodeit.hrbank.demo.domain.backup.entity.BackupHistoryStatus;
import discodeit.hrbank.demo.domain.backup.mapper.BackupHistoryMapper;
import discodeit.hrbank.demo.domain.backup.repository.BackupHistoryRepository;
import discodeit.hrbank.demo.domain.file.dto.FileSaveRequestDto;
import discodeit.hrbank.demo.domain.file.dto.FileSaveResponseDto;
import discodeit.hrbank.demo.domain.file.entity.BinaryContent;
import discodeit.hrbank.demo.domain.file.repository.BinaryContentRepository;
import discodeit.hrbank.demo.domain.file.service.FileService;
import discodeit.hrbank.demo.domain.history.entity.EmployeeChangeHistory;
import discodeit.hrbank.demo.domain.history.repository.EmployeeChangeHistoryRepository;
import discodeit.hrbank.demo.global.exception.BusinessLogicException;
import discodeit.hrbank.demo.global.exception.ExceptionCode;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class BackupHistoryService {

    private final BackupHistoryRepository backupHistoryRepository;
    private final EmployeeChangeHistoryRepository changeHistoryRepository;
    private final BinaryContentRepository binaryContentRepository;
    private final BackupHistoryMapper backupHistoryMapper;
    private final FileService fileService;

    @Transactional
    public BackupResponseDto createBackupHistory(String worker) {
        if (backupHistoryRepository.existsByStatus(BackupHistoryStatus.IN_PROGRESS)) {
            throw new BusinessLogicException(ExceptionCode.BACKUP_ALREADY_RUNNING);
        }

        Instant lastCompletedAt = backupHistoryRepository.findTopByStatusOrderByEndedAtDesc(
                BackupHistoryStatus.COMPLETED).map(BackupHistory::getEndedAt).orElse(null);

        Instant empLatestUpdatedAt = changeHistoryRepository.findTopByOrderByCreatedAtDesc()
                .map(EmployeeChangeHistory::getCreatedAt)
                .orElse(null);

        if (lastCompletedAt == null ||
                (empLatestUpdatedAt != null && lastCompletedAt.isBefore(empLatestUpdatedAt))) {
            BackupHistory backupHistory = new BackupHistory(
                    worker,
                    Instant.now(),
                    null,
                    BackupHistoryStatus.IN_PROGRESS
            );
            return backupHistoryMapper.toBackupDto(backupHistoryRepository.save(backupHistory));
        }

        Instant currentTime = Instant.now();
        BackupHistory backupHistory = new BackupHistory(
                worker,
                currentTime,
                currentTime,
                BackupHistoryStatus.SKIPPED
        );
        return backupHistoryMapper.toBackupDto(backupHistoryRepository.save(backupHistory));
    }

    @Transactional
    public BackupResponseDto updateToCompleted(Long backupHistoryId, Path csvFilePath) {
        return updateWithFile(
                backupHistoryId,
                csvFilePath,
                "text/csv",
                BackupHistoryStatus.COMPLETED
        );
    }

    @Transactional
    public BackupResponseDto updateToFailed(Long backupHistoryId, Path logFilePath) {
        return updateWithFile(
                backupHistoryId,
                logFilePath,
                "text/plain",
                BackupHistoryStatus.FAILED
        );
    }

    @Transactional
    public BackupResponseDto updateToFailedWithoutFile(Long backupHistoryId) {
        BackupHistory history = backupHistoryRepository.findById(backupHistoryId)
                .orElseThrow(() -> new BusinessLogicException(ExceptionCode.BACKUP_HISTORY_NOT_FOUND));

        if (history.getStatus() == BackupHistoryStatus.IN_PROGRESS) {
            history.update(BackupHistoryStatus.FAILED, Instant.now(), null);
        }

        return backupHistoryMapper.toBackupDto(history);
    }

    private BackupResponseDto updateWithFile(
            Long backupHistoryId,
            Path filePath,
            String fileType,
            BackupHistoryStatus status
    ) {
        BackupHistory history = backupHistoryRepository.findById(backupHistoryId)
                .orElseThrow(() -> new BusinessLogicException(ExceptionCode.BACKUP_HISTORY_NOT_FOUND));

        BinaryContent binaryContent = saveBackupFile(filePath, fileType);

        return backupHistoryMapper.toBackupDto(history.update(
                status,
                Instant.now(),
                binaryContent
        ));
    }

    private BinaryContent saveBackupFile(Path filePath, String fileType) {
        byte[] data;

        try {
            data = Files.readAllBytes(filePath);
        } catch (IOException e) {
            throw new BusinessLogicException(ExceptionCode.BACKUP_FILE_SIZE_READ_FAILED, e);
        }

        FileSaveResponseDto savedFile = fileService.save(new FileSaveRequestDto(
                filePath.getFileName()
                        .toString(), fileType, data
        ));

        return binaryContentRepository.getReferenceById(savedFile.id());
    }

    @Transactional(readOnly = true)
    public CursorPageResponseBackupDto findAllBackupHistories(BackupHistorySearchRequestDto request) {
        List<BackupHistory> backupHistories = backupHistoryRepository.findBySearchCondition(request);
        boolean hasNext = backupHistories.size() > request.size();

        List<BackupHistory> pageContent = backupHistories.subList(
                0,
                Math.min(backupHistories.size(), request.size())
        );
        List<BackupResponseDto> content = pageContent.stream()
                .map(backupHistoryMapper::toBackupDto)
                .toList();
        BackupHistory lastBackupHistory = hasNext ? pageContent.get(pageContent.size() - 1) : null;

        String nextCursor = lastBackupHistory == null ? null : createNextCursor(
                lastBackupHistory,
                request.sortField()
        );
        Long nextIdAfter = lastBackupHistory == null ? null : lastBackupHistory.getId();
        long totalElements = backupHistoryRepository.countBySearchCondition(request);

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
            case ENDED_AT -> backupHistory.getEndedAt() ==
                    null ? BackupHistorySearchRequestDto.NULL_CURSOR : backupHistory.getEndedAt()
                    .toString();
            case STATUS -> backupHistory.getStatus().name();
        };
    }

    @Transactional(readOnly = true)
    public BackupResponseDto findLatestBackup(BackupHistoryStatus status) {
        BackupHistorySearchRequestDto request = new BackupHistorySearchRequestDto(
                null,
                status,
                null,
                null,
                null,
                null,
                1,
                BackupHistorySearchRequestDto.SortField.ENDED_AT,
                Sort.Direction.DESC
        );

        return backupHistoryRepository.findBySearchCondition(request)
                .stream()
                .filter(history -> status != BackupHistoryStatus.COMPLETED ||
                        history.getEndedAt() != null)
                .findFirst()
                .map(backupHistoryMapper::toBackupDto)
                .orElse(null);
    }
}