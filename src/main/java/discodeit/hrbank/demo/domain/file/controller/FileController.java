package discodeit.hrbank.demo.domain.file.controller;

import discodeit.hrbank.demo.domain.file.dto.FileDownloadResponseDto;
import discodeit.hrbank.demo.domain.file.service.FileService;
import discodeit.hrbank.demo.global.exception.ErrorResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;

@RestController
@RequestMapping("/api/files")
@RequiredArgsConstructor
public class FileController {

    private final FileService fileService;

    @Operation(summary = "파일 다운로드")
    @ApiResponse(
            responseCode = "200",
            description = "파일 다운로드 성공",
            content = @Content(
                    mediaType = "*/*",
                    schema = @Schema(
                            type = "string",
                            format = "binary"
                    )
            )
    )
    @ApiResponse(
            responseCode = "400",
            description = "잘못된 파일 다운로드 요청",
            content = @Content(
                    mediaType = "application/json",
                    schema = @Schema(
                            implementation = ErrorResponse.class
                    )
            )
    )
    @ApiResponse(
            responseCode = "404",
            description = "파일을 찾을 수 없음",
            content = @Content(
                    mediaType = "application/json",
                    schema = @Schema(
                            implementation = ErrorResponse.class
                    )
            )
    )
    @ApiResponse(
            responseCode = "500",
            description = "파일 다운로드 중 서버 내부 오류 발생",
            content = @Content(
                    mediaType = "application/json",
                    schema = @Schema(
                            implementation = ErrorResponse.class
                    )
            )
    )
    @GetMapping("/{fileId}/download")
    public ResponseEntity<byte[]> download(
            @PathVariable("fileId") Long fileId
    ) {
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