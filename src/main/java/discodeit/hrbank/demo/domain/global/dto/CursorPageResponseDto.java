package discodeit.hrbank.demo.domain.global.dto;

import java.util.List;

public record CursorPageResponseDto<T>(List<T> content, String nextCursor,     // 다음 페이지 정렬 기준 값
                                       Long nextIdAfter,      // 정렬 값이 같을 때 구분용 id
                                       int size, long totalElements, boolean hasNext) {
}
