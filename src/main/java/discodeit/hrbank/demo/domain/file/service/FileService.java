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

    private final BinaryContentRepository binaryContentRepository;
    private final FileStorage fileStorage;

    @Transactional
    public FileSaveResponseDto save(FileSaveRequestDto request) {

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
}