package discodeit.hrbank.demo.domain.file.controller;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;

import discodeit.hrbank.demo.domain.file.controller.api.FileControllerApi;
import discodeit.hrbank.demo.domain.file.dto.FileDownloadResponseDto;
import discodeit.hrbank.demo.domain.file.service.FileService;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/files")
@RequiredArgsConstructor
public class FileController implements FileControllerApi {

    private final FileService fileService;

    @GetMapping("/{fileId}/download")
    public ResponseEntity<byte[]> download(@PathVariable("fileId") Long fileId)
 {
        FileDownloadResponseDto response =
                fileService.download(fileId);

        ContentDisposition contentDisposition =
                ContentDisposition.attachment()
                        .filename(
                                response.fileName(),
                                StandardCharsets.UTF_8
                        )
                        .build();

        return ResponseEntity.ok()
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        contentDisposition.toString()
                )
                .contentType(resolveMediaType(response.fileType()))
                .contentLength(response.data().length)
                .body(response.data());
    }

    private MediaType resolveMediaType(String fileType) {
        try {
            MediaType mediaType =
                    MediaType.parseMediaType(fileType);

            return mediaType.isConcrete()
                    ? mediaType
                    : MediaType.APPLICATION_OCTET_STREAM;

        } catch (IllegalArgumentException e) {
            return MediaType.APPLICATION_OCTET_STREAM;
        }
    }
}