package discodeit.hrbank.demo.domain.file.dto;

public record FileSaveRequestDto(
        String fileName,
        String fileType,
        byte[] data
) {
}