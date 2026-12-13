package discodeit.hrbank.demo.domain.employee.dto;

import java.util.Base64;
import org.springframework.data.domain.Sort;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.json.JsonMapper;

public final class EmployeeCursorCodec {
    // 기존 요청의 원본 정렬값과 새 커서를 구분한다.
    private static final String PREFIX = "v1.";
    private static final JsonMapper MAPPER = JsonMapper.builder()
            .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
            .build();

    private EmployeeCursorCodec() {}

    public static String encode(long id, String sortValue, EmployeeSearchRequestDto request) {
        Cursor cursor = new Cursor(id, sortValue, request.sortField(), request.sortDirection());
        return PREFIX + Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(MAPPER.writeValueAsBytes(cursor));
    }

    static Cursor decode(String token, Long idAfter, EmployeeSearchRequestDto.SortField field,
                         Sort.Direction direction) {
        if (!token.startsWith(PREFIX)) {
            if (idAfter == null || token.isBlank()) {
                throw new IllegalArgumentException("기존 정렬값 커서에는 idAfter가 필요합니다.");
            }
            return new Cursor(idAfter, token, field, direction);
        }

        Cursor cursor;
        try {
            byte[] data = Base64.getUrlDecoder().decode(token.substring(PREFIX.length()));
            cursor = MAPPER.readValue(data, Cursor.class);
        } catch (JacksonException | IllegalArgumentException e) {
            throw new IllegalArgumentException("유효하지 않은 직원 커서입니다.", e);
        }
        if (cursor == null || cursor.id() <= 0 || cursor.sortValue() == null ||
                cursor.sortValue().isBlank() || cursor.field() != field ||
                cursor.direction() != direction || (idAfter != null && cursor.id() != idAfter)) {
            throw new IllegalArgumentException("직원 커서와 조회 조건이 일치하지 않습니다.");
        }
        return cursor;
    }

    record Cursor(long id, String sortValue, EmployeeSearchRequestDto.SortField field,
                  Sort.Direction direction) {
    }
}
