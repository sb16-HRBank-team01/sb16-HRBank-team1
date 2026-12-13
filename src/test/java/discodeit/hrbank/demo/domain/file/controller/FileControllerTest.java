package discodeit.hrbank.demo.domain.file.controller;

import discodeit.hrbank.demo.domain.file.dto.FileDownloadResponseDto;
import discodeit.hrbank.demo.domain.file.service.FileService;
import discodeit.hrbank.demo.global.exception.BusinessLogicException;
import discodeit.hrbank.demo.global.exception.ExceptionCode;
import discodeit.hrbank.demo.global.exception.GlobalExceptionHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.io.IOException;
import java.nio.file.NoSuchFileException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class FileControllerTest {

    private final Long fileId = 1L;
    private final byte[] data = {1, 2, 3, 4, 5};

    @Mock
    private FileService fileService;

    @InjectMocks
    private FileController fileController;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .standaloneSetup(fileController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    @DisplayName("파일 정상 다운로드")
    void downloadSuccess() throws Exception {
        // Given
        mockDownload("test.txt", "text/plain");

        // When & Then
        mockMvc.perform(get("/api/files/{fileId}/download", fileId))
                .andExpect(status().isOk())
                .andExpect(content().bytes(data));

        verify(fileService).download(fileId);
    }

    @Test
    @DisplayName("원본 파일명 유지")
    void downloadOriginalFileName() throws Exception {
        // Given
        mockDownload("test.txt", "text/plain");

        // When
        MvcResult result = mockMvc.perform(
                        get("/api/files/{fileId}/download", fileId))
                .andExpect(status().isOk())
                .andReturn();

        String header = result.getResponse()
                .getHeader(HttpHeaders.CONTENT_DISPOSITION);

        // Then
        assertThat(header).isNotNull();

        ContentDisposition disposition =
                ContentDisposition.parse(header);

        assertThat(disposition.getType())
                .isEqualTo("attachment");

        assertThat(disposition.getFilename())
                .isEqualTo("test.txt");
    }

    @Test
    @DisplayName("한글 파일명 유지")
    void downloadKoreanFileName() throws Exception {
        // Given
        mockDownload("직원정보.csv", "text/csv");

        // When
        MvcResult result = mockMvc.perform(
                        get("/api/files/{fileId}/download", fileId))
                .andExpect(status().isOk())
                .andReturn();

        String header = result.getResponse()
                .getHeader(HttpHeaders.CONTENT_DISPOSITION);

        // Then
        assertThat(header).isNotNull();

        assertThat(ContentDisposition.parse(header)
                .getFilename())
                .isEqualTo("직원정보.csv");
    }

    @Test
    @DisplayName("파일 Content-Type 유지")
    void downloadContentType() throws Exception {
        // Given
        mockDownload("test.png", "image/png");

        // When & Then
        mockMvc.perform(get("/api/files/{fileId}/download", fileId))
                .andExpect(status().isOk())
                .andExpect(content()
                        .contentType(MediaType.IMAGE_PNG));
    }

    @Test
    @DisplayName("파일 Content-Length 일치")
    void downloadContentLength() throws Exception {
        // Given
        mockDownload("test.txt", "text/plain");

        // When & Then
        mockMvc.perform(get("/api/files/{fileId}/download", fileId))
                .andExpect(status().isOk())
                .andExpect(header().string(
                        HttpHeaders.CONTENT_LENGTH,
                        String.valueOf(data.length)
                ));
    }

    @Test
    @DisplayName("잘못된 파일 유형 기본값 적용")
    void downloadInvalidContentType() throws Exception {
        // Given
        mockDownload("test.bin", "invalid-type");

        // When & Then
        mockMvc.perform(get("/api/files/{fileId}/download", fileId))
                .andExpect(status().isOk())
                .andExpect(content().contentType(
                        MediaType.APPLICATION_OCTET_STREAM
                ));
    }

    @Test
    @DisplayName("잘못된 파일 ID 형식은 공통 에러 응답을 반환한다")
    void downloadInvalidFileIdType() throws Exception {
        // When & Then
        mockMvc.perform(get("/api/files/{fileId}/download", "abc"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON
                ))
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message")
                        .value("요청 파라미터 형식이 올바르지 않습니다."))
                .andExpect(jsonPath("$.details").value("fileId"));

        verifyNoInteractions(fileService);
    }

    @Test
    @DisplayName("유효하지 않은 파일 ID는 400 응답을 반환한다")
    void downloadInvalidFileId() throws Exception {
        // Given
        Long invalidFileId = 0L;

        when(fileService.download(invalidFileId))
                .thenThrow(new BusinessLogicException(
                        ExceptionCode.INVALID_FILE_ID
                ));

        // When & Then
        mockMvc.perform(
                        get("/api/files/{fileId}/download", invalidFileId))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON
                ))
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message")
                        .value("유효하지 않은 파일 ID입니다."))
                .andExpect(jsonPath("$.details").doesNotExist());

        verify(fileService).download(invalidFileId);
    }

    @Test
    @DisplayName("존재하지 않는 파일은 404 응답을 반환한다")
    void downloadNonexistentFile() throws Exception {
        // Given
        Long nonexistentFileId = 999L;

        when(fileService.download(nonexistentFileId))
                .thenThrow(new BusinessLogicException(
                        ExceptionCode.FILE_NOT_FOUND,
                        "fileId: " + nonexistentFileId,
                        null
                ));

        // When & Then
        mockMvc.perform(
                        get("/api/files/{fileId}/download", nonexistentFileId))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON
                ))
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message")
                        .value("파일을 찾을 수 없습니다."))
                .andExpect(jsonPath("$.details")
                        .value("fileId: " + nonexistentFileId));

        verify(fileService).download(nonexistentFileId);
    }

    @Test
    @DisplayName("실제 저장 파일이 없으면 500 응답을 반환한다")
    void downloadMissingStoredFile() throws Exception {
        // Given
        when(fileService.download(fileId))
                .thenThrow(new BusinessLogicException(
                        ExceptionCode.STORED_FILE_NOT_FOUND,
                        new NoSuchFileException("missing-file")
                ));

        // When & Then
        mockMvc.perform(get("/api/files/{fileId}/download", fileId))
                .andExpect(status().isInternalServerError())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON
                ))
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.message")
                        .value("저장된 파일을 찾을 수 없습니다."))
                .andExpect(jsonPath("$.details").doesNotExist());

        verify(fileService).download(fileId);
    }

    @Test
    @DisplayName("파일 읽기 실패 시 내부 정보가 제외된 500 응답을 반환한다")
    void downloadReadFailure() throws Exception {
        // Given
        when(fileService.download(fileId))
                .thenThrow(new BusinessLogicException(
                        ExceptionCode.FILE_READ_FAILED,
                        "내부 저장소 정보",
                        new IOException("파일 읽기 실패")
                ));

        // When & Then
        mockMvc.perform(get("/api/files/{fileId}/download", fileId))
                .andExpect(status().isInternalServerError())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON
                ))
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.message")
                        .value("파일을 읽는 데 실패했습니다."))
                .andExpect(jsonPath("$.details").doesNotExist());

        verify(fileService).download(fileId);
    }

    @ParameterizedTest
    @EnumSource(
            value = ExceptionCode.class,
            names = {
                    "FILE_TRANSACTION_REQUIRED",
                    "INVALID_TRASH_STORAGE_PATH",
                    "INVALID_FILE_STORAGE_PATH",
                    "FORBIDDEN_FILE_STORAGE_PATH"
            }
    )
    @DisplayName("파일 관리 서버 내부 예외는 500 응답을 반환한다")
    void fileInternalServerError(ExceptionCode exceptionCode)
            throws Exception {

        // Given
        when(fileService.download(fileId))
                .thenThrow(new BusinessLogicException(
                        exceptionCode,
                        "내부 저장소 정보",
                        null
                ));

        // When & Then
        mockMvc.perform(get("/api/files/{fileId}/download", fileId))
                .andExpect(status().isInternalServerError())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON
                ))
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.message")
                        .value(exceptionCode.getMessage()))
                .andExpect(jsonPath("$.details").doesNotExist());

        verify(fileService).download(fileId);
    }


    private void mockDownload(
            String fileName,
            String fileType
    ) {
        FileDownloadResponseDto response =
                new FileDownloadResponseDto(
                        fileId,
                        fileName,
                        fileType,
                        (long) data.length,
                        data
                );

        when(fileService.download(fileId))
                .thenReturn(response);
    }
}