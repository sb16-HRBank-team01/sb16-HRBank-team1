package discodeit.hrbank.demo.global.exception;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

@Getter
@RequiredArgsConstructor
public enum ExceptionCode {

    // 공통 예외
    INVALID_REQUEST(HttpStatus.BAD_REQUEST, "잘못된 요청입니다."),
    INVALID_REQUEST_BODY(HttpStatus.BAD_REQUEST, "요청 형식이 올바르지 않습니다."),
    INVALID_PARAMETER_TYPE(HttpStatus.BAD_REQUEST, "요청 파라미터 형식이 올바르지 않습니다."),
    DATA_INTEGRITY_VIOLATION(HttpStatus.BAD_REQUEST, "필수값이 누락되었거나 중복된 값입니다."),
    INTERNAL_SERVER_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "서버 내부 오류가 발생했습니다."),

    // 직원 관리
    EMPLOYEE_NOT_FOUND(HttpStatus.NOT_FOUND, "존재하지 않는 직원입니다."),
    DUPLICATE_EMPLOYEE_EMAIL(HttpStatus.BAD_REQUEST, "이미 사용 중인 이메일입니다."),
    INVALID_EMPLOYEE_STATUS(HttpStatus.BAD_REQUEST, "지원하지 않는 직원 상태입니다."),

    // 목록 조회 (정렬 / 페이지네이션)
    INVALID_SORT_FIELD(HttpStatus.BAD_REQUEST, "지원하지 않는 정렬 기준입니다."),
    INVALID_SORT_DIRECTION(HttpStatus.BAD_REQUEST, "정렬 방향은 asc 또는 desc만 가능합니다."),
    INVALID_PAGE_SIZE(HttpStatus.BAD_REQUEST, "페이지 크기는 1 이상 100 이하여야 합니다."),
    INVALID_CURSOR(HttpStatus.BAD_REQUEST, "정렬 기준에 맞지 않는 커서입니다."),
    INVALID_CURSOR_PAIR(HttpStatus.BAD_REQUEST, "cursor와 idAfter는 함께 전달해야 합니다."),
    INVALID_ID_AFTER(HttpStatus.BAD_REQUEST, "idAfter는 양수여야 합니다."),

    // 프로필 이미지
    PROFILE_IMAGE_READ_FAILED(HttpStatus.BAD_REQUEST, "프로필 이미지를 읽을 수 없습니다."),

    // 부서 관리

    // 수정 이력 관리

    // 데이터 백업

    // 파일 관리

    // 대시보드
    INVALID_DATE_RANGE(HttpStatus.BAD_REQUEST, "시작일은 종료일보다 늦을 수 없습니다."),
    INVALID_DATE_TIME_RANGE(HttpStatus.BAD_REQUEST, "시작 일시는 종료 일시보다 늦을 수 없습니다."),
    INVALID_GROUP_BY(HttpStatus.BAD_REQUEST, "지원하지 않는 그룹화 기준입니다.");

    private final HttpStatus status;
    private final String message;
}
