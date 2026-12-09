package discodeit.hrbank.demo.domain.history.dto;

public record DiffDto(
        String propertyName,
        String before,
        String after
) {
}
