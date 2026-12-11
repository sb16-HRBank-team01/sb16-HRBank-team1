package discodeit.hrbank.demo.domain.file.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.UUID;

import discodeit.hrbank.demo.domain.file.dto.FileDownloadResponseDto;
import discodeit.hrbank.demo.domain.file.entity.BinaryContent;
import discodeit.hrbank.demo.domain.file.exception.FileStorageException;
import discodeit.hrbank.demo.domain.file.repository.BinaryContentRepository;
import discodeit.hrbank.demo.domain.file.storage.FileStorage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FileDownloadServiceTest {

    private final Long fileId = 1L;
    private final byte[] data = {1, 2, 3, 4, 5};
    @Mock
    private BinaryContentRepository binaryContentRepository;
    @Mock
    private FileStorage fileStorage;
    @InjectMocks
    private FileService fileService;
    private String storagePath;
    private BinaryContent binaryContent;

    @BeforeEach
    void setUp() {
        storagePath = UUID.randomUUID().toString();
        binaryContent = mock(BinaryContent.class);
    }

    @Test
    @DisplayName("파일 정상 다운로드")
    void downloadSuccess() {
        // Given
        when(binaryContent.getId()).thenReturn(fileId);
        when(binaryContent.getFileName()).thenReturn("test.txt");
        when(binaryContent.getFileType()).thenReturn("text/plain");
        when(binaryContent.getStoragePath()).thenReturn(storagePath);

        when(binaryContentRepository.findById(fileId))
                .thenReturn(Optional.of(binaryContent));

        when(fileStorage.read(storagePath))
                .thenReturn(data);

        // When
        FileDownloadResponseDto result =
                fileService.download(fileId);

        // Then
        assertThat(result.id()).isEqualTo(fileId);
        assertThat(result.fileName()).isEqualTo("test.txt");
        assertThat(result.fileType()).isEqualTo("text/plain");
        assertThat(result.size()).isEqualTo(data.length);
        assertThat(result.data()).containsExactly(data);

        verify(binaryContentRepository).findById(fileId);
        verify(fileStorage).read(storagePath);
    }

    @Test
    @DisplayName("존재하지 않는 파일 ID")
    void downloadNonexistentFile() {
        // Given
        when(binaryContentRepository.findById(fileId))
                .thenReturn(Optional.empty());

        // When & Then
        assertThatThrownBy(() ->
                fileService.download(fileId))
                .isInstanceOf(NoSuchElementException.class)
                .hasMessage("File not found: " + fileId);

        verifyNoInteractions(fileStorage);
    }

    @Test
    @DisplayName("파일 ID가 null인 경우")
    void downloadNullFileId() {
        // When & Then
        assertThatThrownBy(() ->
                fileService.download(null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Invalid file ID.");

        verifyNoInteractions(binaryContentRepository, fileStorage);
    }

    @Test
    @DisplayName("파일 ID가 0인 경우")
    void downloadZeroFileId() {
        // When & Then
        assertThatThrownBy(() ->
                fileService.download(0L))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Invalid file ID.");

        verifyNoInteractions(binaryContentRepository, fileStorage);
    }

    @Test
    @DisplayName("파일 ID가 음수인 경우")
    void downloadNegativeFileId() {
        // When & Then
        assertThatThrownBy(() ->
                fileService.download(-1L))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Invalid file ID.");

        verifyNoInteractions(binaryContentRepository, fileStorage);
    }

    @Test
    @DisplayName("메타데이터는 있지만 실제 파일이 없는 경우")
    void downloadMissingStoredFile() {
        // Given
        when(binaryContent.getStoragePath())
                .thenReturn(storagePath);

        when(binaryContentRepository.findById(fileId))
                .thenReturn(Optional.of(binaryContent));

        when(fileStorage.read(storagePath))
                .thenThrow(new NoSuchElementException(
                        "Stored file not found."
                ));

        // When & Then
        assertThatThrownBy(() ->
                fileService.download(fileId))
                .isInstanceOf(NoSuchElementException.class)
                .hasMessage("Stored file not found.");
    }

    @Test
    @DisplayName("파일 읽기 실패")
    void downloadReadFailure() {
        // Given
        when(binaryContent.getStoragePath())
                .thenReturn(storagePath);

        when(binaryContentRepository.findById(fileId))
                .thenReturn(Optional.of(binaryContent));

        when(fileStorage.read(storagePath))
                .thenThrow(new FileStorageException(
                        "Failed to read file."
                ));

        // When & Then
        assertThatThrownBy(() ->
                fileService.download(fileId))
                .isInstanceOf(FileStorageException.class)
                .hasMessage("Failed to read file.");
    }
}