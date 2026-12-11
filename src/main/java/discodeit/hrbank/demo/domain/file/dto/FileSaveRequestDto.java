package discodeit.hrbank.demo.domain.file.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record FileSaveRequestDto(

        @NotBlank(message = "File name is required.")
        @Size(max = 255, message = "File name must not exceed 255 characters.")
        String fileName,

        @NotBlank(message = "File type is required.")
        @Size(max = 100, message = "File type must not exceed 100 characters.")
        String fileType,

        @NotNull(message = "File data is required.")
        byte[] data

) {
}