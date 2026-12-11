package discodeit.hrbank.demo.domain.file.service;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.UUID;

import discodeit.hrbank.demo.domain.file.entity.BinaryContent;
import discodeit.hrbank.demo.domain.file.exception.FileStorageException;
import discodeit.hrbank.demo.domain.file.repository.BinaryContentRepository;
import discodeit.hrbank.demo.domain.file.storage.FileStorage;
import jakarta.validation.Validator;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FileDeleteServiceTest {

    @Mock
    private BinaryContentRepository binaryContentRepository;

    @Mock
    private FileStorage fileStorage;

    @Mock
    private Validator validator;

    @Mock
    private BinaryContent binaryContent;

    @InjectMocks
    private FileService fileService;

    private Long fileId;
    private String storagePath;

    @BeforeEach
    void setUp() {
        fileId = 1L;
        storagePath = UUID.randomUUID().toString();

        TransactionSynchronizationManager.initSynchronization();

        TransactionSynchronizationManager
                .setActualTransactionActive(true);
    }

    @AfterEach
    void tearDown() {
        if (TransactionSynchronizationManager
                .isSynchronizationActive()) {

            TransactionSynchronizationManager
                    .clearSynchronization();
        }

        TransactionSynchronizationManager.clear();
    }

    @Test
    @DisplayName("파일 삭제에 성공한다")
    void deleteSuccess() {
        // Given
        prepareFile();

        when(fileStorage.moveToTrash(storagePath))
                .thenReturn(true);

        // When
        fileService.delete(fileId);

        completeTransaction(
                TransactionSynchronization.STATUS_COMMITTED
        );

        // Then
        verify(binaryContentRepository).delete(binaryContent);
        verify(binaryContentRepository).flush();
        verify(fileStorage).moveToTrash(storagePath);
        verify(fileStorage).deleteFromTrash(storagePath);

        verify(fileStorage, never())
                .restoreFromTrash(storagePath);
    }

    @Test
    @DisplayName("트랜잭션 커밋 전에는 파일을 최종 삭제하지 않는다")
    void doNotDeleteBeforeCommit() {
        // Given
        prepareFile();

        when(fileStorage.moveToTrash(storagePath))
                .thenReturn(true);

        // When
        fileService.delete(fileId);

        // Then
        verify(fileStorage).moveToTrash(storagePath);

        verify(fileStorage, never())
                .deleteFromTrash(storagePath);
    }

    @Test
    @DisplayName("존재하지 않는 파일을 삭제하면 예외가 발생한다")
    void deleteNonexistentFile() {
        // Given
        when(binaryContentRepository.findById(fileId))
                .thenReturn(Optional.empty());

        // When & Then
        assertThatThrownBy(
                () -> fileService.delete(fileId)
        )
                .isInstanceOf(NoSuchElementException.class)
                .hasMessage("File not found: " + fileId);

        verifyNoInteractions(fileStorage);
    }

    @Test
    @DisplayName("파일 ID가 null이면 예외가 발생한다")
    void deleteNullId() {
        // When & Then
        assertThatThrownBy(
                () -> fileService.delete(null)
        )
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Invalid file ID.");

        verifyNoInteractions(
                binaryContentRepository,
                fileStorage
        );
    }

    @Test
    @DisplayName("파일 ID가 0이면 예외가 발생한다")
    void deleteZeroId() {
        // When & Then
        assertThatThrownBy(
                () -> fileService.delete(0L)
        )
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Invalid file ID.");

        verifyNoInteractions(
                binaryContentRepository,
                fileStorage
        );
    }

    @Test
    @DisplayName("파일 ID가 음수이면 예외가 발생한다")
    void deleteNegativeId() {
        // When & Then
        assertThatThrownBy(
                () -> fileService.delete(-1L)
        )
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Invalid file ID.");

        verifyNoInteractions(
                binaryContentRepository,
                fileStorage
        );
    }

    @Test
    @DisplayName("FK 제약조건 위반 시 실제 파일을 이동하지 않는다")
    void deleteReferencedFile() {
        // Given
        prepareFile();

        doThrow(new DataIntegrityViolationException(
                "Foreign key constraint violation."
        ))
                .when(binaryContentRepository)
                .flush();

        // When & Then
        assertThatThrownBy(
                () -> fileService.delete(fileId)
        ).isInstanceOf(
                DataIntegrityViolationException.class
        );

        verifyNoInteractions(fileStorage);
    }

    @Test
    @DisplayName("파일 이동에 실패하면 예외가 발생한다")
    void moveToTrashFailure() {
        // Given
        prepareFile();

        when(fileStorage.moveToTrash(storagePath))
                .thenThrow(new FileStorageException(
                        "Failed to move file to trash."
                ));

        // When & Then
        assertThatThrownBy(
                () -> fileService.delete(fileId)
        ).isInstanceOf(FileStorageException.class);

        completeTransaction(
                TransactionSynchronization.STATUS_ROLLED_BACK
        );

        verify(fileStorage, never())
                .deleteFromTrash(storagePath);

        verify(fileStorage, never())
                .restoreFromTrash(storagePath);
    }

    @Test
    @DisplayName("트랜잭션 롤백 시 실제 파일을 복구한다")
    void restoreFileAfterRollback() {
        // Given
        prepareFile();

        when(fileStorage.moveToTrash(storagePath))
                .thenReturn(true);

        // When
        fileService.delete(fileId);

        completeTransaction(
                TransactionSynchronization.STATUS_ROLLED_BACK
        );

        // Then
        verify(fileStorage).restoreFromTrash(storagePath);

        verify(fileStorage, never())
                .deleteFromTrash(storagePath);
    }

    @Test
    @DisplayName("실제 파일이 없어도 메타데이터를 삭제한다")
    void deleteMissingPhysicalFile() {
        // Given
        prepareFile();

        when(fileStorage.moveToTrash(storagePath))
                .thenReturn(false);

        // When
        fileService.delete(fileId);

        completeTransaction(
                TransactionSynchronization.STATUS_COMMITTED
        );

        // Then
        verify(binaryContentRepository).delete(binaryContent);
        verify(binaryContentRepository).flush();

        verify(fileStorage, never())
                .deleteFromTrash(storagePath);

        verify(fileStorage, never())
                .restoreFromTrash(storagePath);
    }

    @Test
    @DisplayName("중복 삭제 요청 시 예외가 발생한다")
    void deleteTwice() {
        // Given
        when(binaryContentRepository.findById(fileId))
                .thenReturn(Optional.of(binaryContent))
                .thenReturn(Optional.empty());

        when(binaryContent.getStoragePath())
                .thenReturn(storagePath);

        when(fileStorage.moveToTrash(storagePath))
                .thenReturn(true);

        // When
        fileService.delete(fileId);

        completeTransaction(
                TransactionSynchronization.STATUS_COMMITTED
        );

        // Then
        assertThatThrownBy(
                () -> fileService.delete(fileId)
        ).isInstanceOf(NoSuchElementException.class);

        verify(binaryContentRepository, times(1))
                .delete(binaryContent);

        verify(fileStorage, times(1))
                .deleteFromTrash(storagePath);
    }

    @Test
    @DisplayName("트랜잭션이 활성화되지 않으면 삭제할 수 없다")
    void deleteWithoutTransaction() {
        // Given
        TransactionSynchronizationManager
                .setActualTransactionActive(false);

        // When & Then
        assertThatThrownBy(
                () -> fileService.delete(fileId)
        ).isInstanceOf(IllegalStateException.class);

        verifyNoInteractions(
                binaryContentRepository,
                fileStorage
        );
    }

    @Test
    @DisplayName("읽기 전용 트랜잭션에서는 삭제할 수 없다")
    void deleteWithReadOnlyTransaction() {
        // Given
        TransactionSynchronizationManager
                .setCurrentTransactionReadOnly(true);

        // When & Then
        assertThatThrownBy(
                () -> fileService.delete(fileId)
        ).isInstanceOf(IllegalStateException.class);

        verifyNoInteractions(
                binaryContentRepository,
                fileStorage
        );
    }

    @Test
    @DisplayName("커밋 이후 최종 삭제 실패 시 복구를 시도하지 않는다")
    void deleteFromTrashFailure() {
        // Given
        prepareFile();

        when(fileStorage.moveToTrash(storagePath))
                .thenReturn(true);

        doThrow(new FileStorageException(
                "Failed to delete file from trash."
        ))
                .when(fileStorage)
                .deleteFromTrash(storagePath);

        // When
        fileService.delete(fileId);

        // Then
        assertThatCode(() -> completeTransaction(
                TransactionSynchronization.STATUS_COMMITTED
        )).doesNotThrowAnyException();

        verify(fileStorage).deleteFromTrash(storagePath);

        verify(fileStorage, never())
                .restoreFromTrash(storagePath);
    }

    @Test
    @DisplayName("트랜잭션 상태가 불명확하면 임시 파일을 유지한다")
    void unknownTransactionStatus() {
        // Given
        prepareFile();

        when(fileStorage.moveToTrash(storagePath))
                .thenReturn(true);

        // When
        fileService.delete(fileId);

        completeTransaction(
                TransactionSynchronization.STATUS_UNKNOWN
        );

        // Then
        verify(fileStorage, never())
                .deleteFromTrash(storagePath);

        verify(fileStorage, never())
                .restoreFromTrash(storagePath);
    }

    private void prepareFile() {
        when(binaryContentRepository.findById(fileId))
                .thenReturn(Optional.of(binaryContent));

        when(binaryContent.getStoragePath())
                .thenReturn(storagePath);
    }

    private void completeTransaction(int status) {
        TransactionSynchronizationManager
                .getSynchronizations()
                .forEach(synchronization ->
                        synchronization.afterCompletion(status)
                );
    }
}