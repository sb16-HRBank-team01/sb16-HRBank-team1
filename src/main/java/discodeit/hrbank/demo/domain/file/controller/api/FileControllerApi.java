package discodeit.hrbank.demo.domain.file.controller.api;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import discodeit.hrbank.demo.global.exception.ErrorResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;

@Tag(name = "파일 관리", description = "파일 관리 API")
public interface FileControllerApi {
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
    ResponseEntity<byte[]> download(@PathVariable("fileId") Long fileId);
}
