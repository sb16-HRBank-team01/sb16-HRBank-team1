package discodeit.hrbank.demo.domain.file.dto;

public record BinaryContentResponseDto(
        Long id,
        String fileName,
        String fileType,
        Long size,
        String storagePath
) {
}
