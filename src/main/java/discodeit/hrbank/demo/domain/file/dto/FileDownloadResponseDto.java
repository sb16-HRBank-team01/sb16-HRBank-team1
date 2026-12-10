package discodeit.hrbank.demo.domain.file.dto;

public record FileDownloadResponseDto(
        Long id,
        String fileName,
        String fileType,
        Long size,
        byte[] data
) {
}