package discodeit.hrbank.demo.domain.file.service;

import discodeit.hrbank.demo.domain.file.dto.FileSaveRequestDto;
import discodeit.hrbank.demo.domain.file.dto.FileSaveResponseDto;
import discodeit.hrbank.demo.domain.file.entity.BinaryContent;
import discodeit.hrbank.demo.domain.file.repository.BinaryContentRepository;
import discodeit.hrbank.demo.domain.file.storage.FileStorage;
import discodeit.hrbank.demo.global.exception.BusinessLogicException;
import discodeit.hrbank.demo.global.exception.ExceptionCode;
import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FileServiceTest {

    @Mock
    private BinaryContentRepository binaryContentRepository;

    @Mock
    private FileStorage fileStorage;

    private FileService fileService;

    private ValidatorFactory validatorFactory;

    private FileSaveRequestDto request;

    @BeforeEach
    void setUp() {
        validatorFactory =
                Validation.buildDefaultValidatorFactory();

        fileService = new FileService(
                binaryContentRepository,
                fileStorage,
                validatorFactory.getValidator()
        );

        request = new FileSaveRequestDto(
                "test.txt",
                "text/plain",
                new byte[]{1, 2, 3}
        );

        TransactionSynchronizationManager.initSynchronization();
        TransactionSynchronizationManager
                .setActualTransactionActive(true);
    }

    @AfterEach
    void tearDown() {
        TransactionSynchronizationManager.clear();

        if (validatorFactory != null) {
            validatorFactory.close();
        }
    }

    @Test
    @DisplayName("파일 저장에 성공한다")
    void saveSuccess() {
        // Given
        when(fileStorage.save(request.data()))
                .thenReturn("storage-path");

        when(binaryContentRepository.saveAndFlush(
                any(BinaryContent.class)
        )).thenAnswer(invocation ->
                invocation.getArgument(0)
        );

        // When
        FileSaveResponseDto response =
                fileService.save(request);

        // Then
        assertThat(response.fileName())
                .isEqualTo("test.txt");

        assertThat(response.fileType())
                .isEqualTo("text/plain");

        assertThat(response.size())
                .isEqualTo(3L);

        verify(fileStorage).save(request.data());
    }

    @Test
    @DisplayName("파일 메타데이터를 저장한다")
    void saveMetadata() {
        // Given
        when(fileStorage.save(request.data()))
                .thenReturn("storage-path");

        when(binaryContentRepository.saveAndFlush(
                any(BinaryContent.class)
        )).thenAnswer(invocation ->
                invocation.getArgument(0)
        );

        // When
        fileService.save(request);

        // Then
        ArgumentCaptor<BinaryContent> captor =
                ArgumentCaptor.forClass(BinaryContent.class);

        verify(binaryContentRepository)
                .saveAndFlush(captor.capture());

        BinaryContent savedContent = captor.getValue();

        assertThat(savedContent.getFileName())
                .isEqualTo("test.txt");

        assertThat(savedContent.getFileType())
                .isEqualTo("text/plain");

        assertThat(savedContent.getSize())
                .isEqualTo(3L);

        assertThat(savedContent.getStoragePath())
                .isEqualTo("storage-path");
    }

    @Test
    @DisplayName("동일한 파일명도 개별적으로 저장한다")
    void saveSameFileName() {
        // Given
        when(fileStorage.save(request.data()))
                .thenReturn("first-path", "second-path");

        when(binaryContentRepository.saveAndFlush(
                any(BinaryContent.class)
        )).thenAnswer(invocation ->
                invocation.getArgument(0)
        );

        // When
        fileService.save(request);
        fileService.save(request);

        // Then
        ArgumentCaptor<BinaryContent> captor =
                ArgumentCaptor.forClass(BinaryContent.class);

        verify(binaryContentRepository, times(2))
                .saveAndFlush(captor.capture());

        assertThat(captor.getAllValues())
                .extracting(BinaryContent::getFileName)
                .containsExactly("test.txt", "test.txt");

        assertThat(captor.getAllValues())
                .extracting(BinaryContent::getStoragePath)
                .containsExactly("first-path", "second-path");
    }

    @Test
    @DisplayName("잘못된 파일명이면 예외가 발생한다")
    void invalidFileName() {
        // Given
        FileSaveRequestDto invalidRequest =
                new FileSaveRequestDto(
                        "../test.txt",
                        "text/plain",
                        new byte[]{1}
                );

        // When & Then
        assertThatThrownBy(
                () -> fileService.save(invalidRequest)
        ).isInstanceOfSatisfying(
                BusinessLogicException.class,
                exception -> {
                    assertThat(exception.getExceptionCode())
                            .isEqualTo(ExceptionCode.INVALID_FILE_NAME);
                    assertThat(exception.getDetails())
                            .isNull();
                }
        ).hasMessage("Invalid file name.");

        verifyNoInteractions(
                fileStorage,
                binaryContentRepository
        );
    }

    @Test
    @DisplayName("파일명이 255자를 초과하면 예외가 발생한다")
    void fileNameTooLong() {
        // Given
        FileSaveRequestDto invalidRequest =
                new FileSaveRequestDto(
                        "a".repeat(256),
                        "text/plain",
                        new byte[]{1}
                );

        // When & Then
        assertThatThrownBy(
                () -> fileService.save(invalidRequest)
        ).isInstanceOfSatisfying(
                BusinessLogicException.class,
                exception -> {
                    assertThat(exception.getExceptionCode())
                            .isEqualTo(ExceptionCode.INVALID_FILE_REQUEST);
                    assertThat(exception.getDetails())
                            .isNotBlank();
                }
        ).hasMessage("Invalid file save request.");

        verifyNoInteractions(
                fileStorage,
                binaryContentRepository
        );
    }

    @Test
    @DisplayName("파일 유형이 비어 있으면 예외가 발생한다")
    void invalidFileType() {
        // Given
        FileSaveRequestDto invalidRequest =
                new FileSaveRequestDto(
                        "test.txt",
                        "",
                        new byte[]{1}
                );

        // When & Then
        assertThatThrownBy(
                () -> fileService.save(invalidRequest)
        ).isInstanceOfSatisfying(
                BusinessLogicException.class,
                exception -> {
                    assertThat(exception.getExceptionCode())
                            .isEqualTo(ExceptionCode.INVALID_FILE_REQUEST);
                    assertThat(exception.getDetails())
                            .isNotBlank();
                }
        ).hasMessage("Invalid file save request.");

        verifyNoInteractions(
                fileStorage,
                binaryContentRepository
        );
    }

    @Test
    @DisplayName("파일 데이터가 null이면 예외가 발생한다")
    void nullFileData() {
        // Given
        FileSaveRequestDto invalidRequest =
                new FileSaveRequestDto(
                        "test.txt",
                        "text/plain",
                        null
                );

        // When & Then
        assertThatThrownBy(
                () -> fileService.save(invalidRequest)
        ).isInstanceOfSatisfying(
                BusinessLogicException.class,
                exception -> {
                    assertThat(exception.getExceptionCode())
                            .isEqualTo(ExceptionCode.INVALID_FILE_REQUEST);
                    assertThat(exception.getDetails())
                            .isNotBlank();
                }
        ).hasMessage("Invalid file save request.");

        verifyNoInteractions(
                fileStorage,
                binaryContentRepository
        );
    }

    @Test
    @DisplayName("실제 파일 저장 실패 시 DB에 저장하지 않는다")
    void fileStorageFailure() {
        // Given
        when(fileStorage.save(request.data()))
                .thenThrow(new BusinessLogicException(
                        ExceptionCode.FILE_SAVE_FAILED
                ));

        // When & Then
        assertThatThrownBy(
                () -> fileService.save(request)
        ).isInstanceOfSatisfying(
                BusinessLogicException.class,
                exception -> assertThat(exception.getExceptionCode())
                        .isEqualTo(ExceptionCode.FILE_SAVE_FAILED)
        ).hasMessage("파일 저장에 실패했습니다.");

        verifyNoInteractions(binaryContentRepository);
    }

    @Test
    @DisplayName("트랜잭션이 없으면 파일을 저장하지 않는다")
    void noTransaction() {
        // Given
        TransactionSynchronizationManager
                .setActualTransactionActive(false);

        // When & Then
        assertThatThrownBy(
                () -> fileService.save(request)
        ).isInstanceOfSatisfying(
                BusinessLogicException.class,
                exception -> assertThat(exception.getExceptionCode())
                        .isEqualTo(ExceptionCode.FILE_TRANSACTION_REQUIRED)
        ).hasMessage("File operation requires a writable transaction.");

        verifyNoInteractions(
                fileStorage,
                binaryContentRepository
        );
    }

    @Test
    @DisplayName("DB 저장 실패 후 롤백되면 실제 파일을 정리한다")
    void databaseSaveFailure() {
        // Given
        when(fileStorage.save(request.data()))
                .thenReturn("storage-path");

        when(binaryContentRepository.saveAndFlush(
                any(BinaryContent.class)
        )).thenThrow(new DataIntegrityViolationException(
                "DB 저장 실패"
        ));

        // When
        assertThatThrownBy(
                () -> fileService.save(request)
        ).isInstanceOf(
                DataIntegrityViolationException.class
        );

        TransactionSynchronizationManager
                .getSynchronizations()
                .forEach(synchronization ->
                        synchronization.afterCompletion(
                                TransactionSynchronization
                                        .STATUS_ROLLED_BACK
                        )
                );

        // Then
        verify(fileStorage).delete("storage-path");
    }

    @Test
    @DisplayName("트랜잭션 커밋 시 저장된 파일을 유지한다")
    void keepFileAfterCommit() {
        // Given
        when(fileStorage.save(request.data()))
                .thenReturn("storage-path");

        when(binaryContentRepository.saveAndFlush(
                any(BinaryContent.class)
        )).thenAnswer(invocation ->
                invocation.getArgument(0)
        );

        // When
        fileService.save(request);

        TransactionSynchronizationManager
                .getSynchronizations()
                .forEach(synchronization ->
                        synchronization.afterCompletion(
                                TransactionSynchronization
                                        .STATUS_COMMITTED
                        )
                );

        // Then
        verify(fileStorage, never()).delete(anyString());
    }
}