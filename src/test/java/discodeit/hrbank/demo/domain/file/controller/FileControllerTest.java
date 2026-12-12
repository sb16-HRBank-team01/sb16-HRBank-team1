package discodeit.hrbank.demo.domain.file.controller;

import discodeit.hrbank.demo.domain.file.dto.FileDownloadResponseDto;
import discodeit.hrbank.demo.domain.file.service.FileService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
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
    @DisplayName("잘못된 파일 ID 형식")
    void downloadInvalidFileIdType() throws Exception {
        // When & Then
        mockMvc.perform(get("/api/files/{fileId}/download", "abc"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(fileService);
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