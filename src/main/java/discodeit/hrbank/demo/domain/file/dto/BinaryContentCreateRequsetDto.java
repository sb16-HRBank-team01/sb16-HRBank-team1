package discodeit.hrbank.demo.domain.file.dto;

public record BinaryContentCreateRequsetDto(String fileName, String fileType, Long size,
                                            String storagePath) {
}
