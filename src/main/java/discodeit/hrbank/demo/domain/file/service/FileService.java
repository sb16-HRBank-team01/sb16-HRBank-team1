package discodeit.hrbank.demo.domain.file.service;

import discodeit.hrbank.demo.domain.file.dto.FileDownloadResponseDto;
import discodeit.hrbank.demo.domain.file.dto.FileSaveRequestDto;
import discodeit.hrbank.demo.domain.file.dto.FileSaveResponseDto;
import discodeit.hrbank.demo.domain.file.entity.BinaryContent;
import discodeit.hrbank.demo.domain.file.repository.BinaryContentRepository;
import discodeit.hrbank.demo.domain.file.storage.FileStorage;
import discodeit.hrbank.demo.global.exception.BusinessLogicException;
import discodeit.hrbank.demo.global.exception.ExceptionCode;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class FileService {

    private final BinaryContentRepository binaryContentRepository;
    private final FileStorage fileStorage;
    private final Validator validator;

    @Transactional
    public FileSaveResponseDto save(FileSaveRequestDto request) {

        validateRequest(request);
        validateTransaction();

        String storagePath = fileStorage.save(request.data());

        registerRollbackCleanup(storagePath);

        BinaryContent binaryContent = new BinaryContent(
                request.fileName(),
                request.fileType(),
                (long) request.data().length,
                storagePath
        );

        BinaryContent savedContent =
                binaryContentRepository.saveAndFlush(binaryContent);

        return new FileSaveResponseDto(
                savedContent.getId(),
                savedContent.getFileName(),
                savedContent.getFileType(),
                savedContent.getSize(),
                savedContent.getCreatedAt()
        );
    }

    @Transactional(readOnly = true)
    public FileDownloadResponseDto download(Long fileId) {

        if (fileId == null || fileId <= 0) {
            throw new BusinessLogicException(
                    ExceptionCode.INVALID_FILE_ID
            );
        }

        BinaryContent binaryContent =
                binaryContentRepository.findById(fileId)
                        .orElseThrow(() -> new BusinessLogicException(
                                ExceptionCode.FILE_NOT_FOUND,
                                "fileId: " + fileId,
                                null
                        ));

        byte[] data = fileStorage.read(
                binaryContent.getStoragePath()
        );

        return new FileDownloadResponseDto(
                binaryContent.getId(),
                binaryContent.getFileName(),
                binaryContent.getFileType(),
                (long) data.length,
                data
        );
    }

    @Transactional
    public void delete(Long fileId) {

        if (fileId == null || fileId <= 0) {
            throw new BusinessLogicException(
                    ExceptionCode.INVALID_FILE_ID
            );
        }

        validateTransaction();

        BinaryContent binaryContent =
                binaryContentRepository.findById(fileId)
                        .orElseThrow(() ->
                                new BusinessLogicException(
                                        ExceptionCode.FILE_NOT_FOUND,
                                        "fileId: " + fileId,
                                        null
                                )
                        );

        String storagePath = binaryContent.getStoragePath();

        binaryContentRepository.delete(binaryContent);
        binaryContentRepository.flush();

        AtomicBoolean movedToTrash = new AtomicBoolean(false);

        registerDeleteSynchronization(
                storagePath,
                movedToTrash
        );

        movedToTrash.set(
                fileStorage.moveToTrash(storagePath)
        );
    }

    private void registerDeleteSynchronization(
            String storagePath,
            AtomicBoolean movedToTrash
    ) {
        TransactionSynchronizationManager.registerSynchronization(
                new TransactionSynchronization() {

                    @Override
                    public int getOrder() {
                        return -1;
                    }

                    @Override
                    public void afterCompletion(int status) {

                        if (!movedToTrash.get()) {
                            return;
                        }

                        try {
                            if (status == STATUS_COMMITTED) {

                                fileStorage.deleteFromTrash(
                                        storagePath
                                );

                            } else if (status == STATUS_ROLLED_BACK) {

                                fileStorage.restoreFromTrash(
                                        storagePath
                                );

                            } else {
                                log.error(
                                        "Unknown transaction status. Check trash file: {}",
                                        storagePath
                                );
                            }

                        } catch (RuntimeException e) {
                            log.error(
                                    "Failed to complete file deletion. Status: {}, path: {}",
                                    status,
                                    storagePath,
                                    e
                            );
                        }
                    }
                }
        );
    }

    private void validateTransaction() {
        if (!TransactionSynchronizationManager.isActualTransactionActive()
                || !TransactionSynchronizationManager.isSynchronizationActive()
                || TransactionSynchronizationManager.isCurrentTransactionReadOnly()) {

            throw new BusinessLogicException(
                    ExceptionCode.FILE_TRANSACTION_REQUIRED
            );
        }
    }

    private void registerRollbackCleanup(String storagePath) {
        try {
            TransactionSynchronizationManager.registerSynchronization(
                    new TransactionSynchronization() {

                        @Override
                        public void afterCompletion(int status) {
                            if (status == STATUS_ROLLED_BACK) {
                                cleanupFile(storagePath);
                            } else if (status == STATUS_UNKNOWN) {
                                log.error(
                                        "Unknown transaction status. Check stored file: {}",
                                        storagePath
                                );
                            }
                        }
                    }
            );
        } catch (RuntimeException e) {
            cleanupFile(storagePath);
            throw e;
        }
    }

    private void cleanupFile(String storagePath) {
        try {
            fileStorage.delete(storagePath);
        } catch (RuntimeException e) {
            log.error(
                    "Failed to clean up file: {}",
                    storagePath,
                    e
            );
        }
    }

    private void validateRequest(FileSaveRequestDto request) {
        if (request == null) {
            throw new BusinessLogicException(
                    ExceptionCode.FILE_REQUEST_REQUIRED
            );
        }

        Set<ConstraintViolation<FileSaveRequestDto>> violations =
                validator.validate(request);

        if (!violations.isEmpty()) {
            String message = violations.stream()
                    .map(ConstraintViolation::getMessage)
                    .sorted()
                    .collect(Collectors.joining(", "));

            throw new BusinessLogicException(
                    ExceptionCode.INVALID_FILE_REQUEST,
                    message,
                    null
            );
        }

        String fileName = request.fileName();
        String fileType = request.fileType();

        if (fileName.contains("/") ||
                fileName.contains("\\") ||
                fileName.contains(":") ||
                fileName.equals(".") ||
                fileName.equals("..") ||
                fileName.chars().anyMatch(Character::isISOControl)) {

            throw new BusinessLogicException(
                    ExceptionCode.INVALID_FILE_NAME
            );
        }

        if (fileType.chars().anyMatch(Character::isISOControl)) {
            throw new BusinessLogicException(
                    ExceptionCode.INVALID_FILE_TYPE
            );
        }
    }
}