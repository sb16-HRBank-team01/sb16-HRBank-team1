package discodeit.hrbank.demo.domain.history.entity;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum ChangeType {
    CREATED("직원 추가"),
    UPDATED("정보 수정"),
    DELETED("직원 삭제");

    private final String description;        //changeType.getDescription()만 호출해서 한글로 표시할수 있게
}
