package discodeit.hrbank.demo.domain.department.dto;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnore;
import discodeit.hrbank.demo.global.exception.BusinessLogicException;
import discodeit.hrbank.demo.global.exception.ExceptionCode;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Map;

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
                parseDate(date),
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
            throw new BusinessLogicException(
                    ExceptionCode.INVALID_REQUEST_BODY,
                    field + "는 문자열이어야 합니다.",
                    null
            );
        }

        return text;
    }

    private static LocalDate parseDate(String date) {
        if (date == null) {
            return null;
        }

        try {
            return LocalDate.parse(date);
        } catch (DateTimeParseException e) {
            throw new BusinessLogicException(
                    ExceptionCode.INVALID_REQUEST_BODY,
                    "establishedDate는 yyyy-MM-dd 형식의 유효한 날짜여야 합니다.",
                    e
            );
        }
    }
}