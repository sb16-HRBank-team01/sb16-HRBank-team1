package discodeit.hrbank.demo.domain.file.service;

import discodeit.hrbank.demo.domain.file.dto.FileSaveRequestDto;
import discodeit.hrbank.demo.domain.file.dto.FileSaveResponseDto;
import discodeit.hrbank.demo.domain.file.entity.BinaryContent;
import discodeit.hrbank.demo.domain.file.repository.BinaryContentRepository;
import discodeit.hrbank.demo.domain.file.storage.FileStorage;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Service
@RequiredArgsConstructor
public class FileService {

    private static final int MAX_FILE_NAME_LENGTH = 255;
    private static final int MAX_FILE_TYPE_LENGTH = 100;

    private final BinaryContentRepository binaryContentRepository;
    private final FileStorage fileStorage;

    @Transactional
    public FileSaveResponseDto save(FileSaveRequestDto request) {

        validateRequest(request);

        String storagePath = fileStorage.save(request.data());

        TransactionSynchronizationManager.registerSynchronization(
                new TransactionSynchronization() {

                    @Override
                    public void afterCompletion(int status) {
                        if (status == STATUS_ROLLED_BACK) {
                            fileStorage.delete(storagePath);
                        }
                    }
                }
        );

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

    private void validateRequest(FileSaveRequestDto request) {
        if (request == null) {
            throw new IllegalArgumentException(
                    "파일 저장 요청은 필수입니다."
            );
        }

        String fileName = request.fileName();
        String fileType = request.fileType();

        if (fileName == null || fileName.isBlank()) {
            throw new IllegalArgumentException(
                    "파일명은 필수입니다."
            );
        }

        if (fileName.length() > MAX_FILE_NAME_LENGTH) {
            throw new IllegalArgumentException(
                    "파일명은 255자 이하여야 합니다."
            );
        }

        if (fileName.contains("/") ||
                fileName.contains("\\") ||
                fileName.contains(":") ||
                fileName.equals(".") ||
                fileName.equals("..") ||
                fileName.chars().anyMatch(Character::isISOControl)) {

            throw new IllegalArgumentException(
                    "유효하지 않은 파일명입니다."
            );
        }

        if (fileType == null || fileType.isBlank()) {
            throw new IllegalArgumentException(
                    "파일 유형은 필수입니다."
            );
        }

        if (fileType.length() > MAX_FILE_TYPE_LENGTH) {
            throw new IllegalArgumentException(
                    "파일 유형은 100자 이하여야 합니다."
            );
        }

        if (fileType.chars().anyMatch(Character::isISOControl)) {
            throw new IllegalArgumentException(
                    "유효하지 않은 파일 유형입니다."
            );
        }

        if (request.data() == null) {
            throw new IllegalArgumentException(
                    "파일 데이터는 필수입니다."
            );
        }
    }
}