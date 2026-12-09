package discodeit.hrbank.demo.domain.history.dto;

public record DiffResponseDto(
        String propertyName,
        String before,
        String after
) {
}
