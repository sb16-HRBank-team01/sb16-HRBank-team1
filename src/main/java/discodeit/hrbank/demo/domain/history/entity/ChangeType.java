package discodeit.hrbank.demo.domain.history.entity;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum ChangeType {
    CREATED, //직원 추가
    UPDATED, //정보 수정
    DELETED  //직원 삭제
}
