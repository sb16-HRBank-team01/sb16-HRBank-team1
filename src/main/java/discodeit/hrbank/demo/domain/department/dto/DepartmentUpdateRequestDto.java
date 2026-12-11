package discodeit.hrbank.demo.domain.department.dto;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnore;

import java.time.LocalDate;
import java.util.Map;

import io.swagger.v3.oas.annotations.media.Schema;

public record DepartmentUpdateRequestDto(
        String name,
        String description,
        LocalDate establishedDate,

        @JsonIgnore
        @Schema(hidden = true)
        boolean nameProvided,

        @JsonIgnore
        @Schema(hidden = true)
        boolean descriptionProvided,

        @JsonIgnore
        @Schema(hidden = true)
        boolean establishedDateProvided
) {

    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static DepartmentUpdateRequestDto from(
            Map<String, Object> request
    ) {
        String name = readString(request, "name");
        String description = readString(request, "description");
        String date = readString(request, "establishedDate");

        return new DepartmentUpdateRequestDto(
                name,
                description,
                date == null ? null : LocalDate.parse(date),
                request.containsKey("name"),
                request.containsKey("description"),
                request.containsKey("establishedDate")
        );
    }

    private static String readString(
            Map<String, Object> request,
            String field
    ) {
        Object value = request.get(field);

        if (value == null) {
            return null;
        }

        if (!(value instanceof String text)) {
            throw new IllegalArgumentException(
                    field + "는 문자열이어야 합니다."
            );
        }

        return text;
    }
}