package discodeit.hrbank.demo.domain.file.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record FileSaveRequestDto(

        @NotBlank(message = "파일명은 필수입니다.")
        @Size(max = 255, message = "파일명은 255자 이하여야 합니다.")
        String fileName,

        @NotBlank(message = "파일 유형은 필수입니다.")
        @Size(max = 100, message = "파일 유형은 100자 이하여야 합니다.")
        String fileType,

        @NotNull(message = "파일 데이터는 필수입니다.")
        byte[] data

) {
}