package discodeit.hrbank.demo.global.exception;

import org.springframework.http.HttpStatus;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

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

    // 부서 관리

    // 수정 이력 관리

    // 데이터 백업

    // 파일 관리
    BACKUP_ALREADY_RUNNING(HttpStatus.CONFLICT, "이미 진행중인 백업이 존재합니다."),
    BACKUP_FILE_CREATE_FAILED(HttpStatus.INTERNAL_SERVER_ERROR, "백업 파일 생성에 실패했습니다."),
    BACKUP_TEMP_FILE_DELETE_FAILED(HttpStatus.INTERNAL_SERVER_ERROR, "임시 백업 파일 삭제에 실패했습니다."),
    BACKUP_ERROR_LOG_CREATE_FAILED(HttpStatus.INTERNAL_SERVER_ERROR, "백업 오류 로그 파일 생성에 실패했습니다."),
    BACKUP_HISTORY_NOT_FOUND(HttpStatus.NOT_FOUND, "백업 이력이 존재하지 않습니다."),
    BACKUP_HISTORY_SAVE_FAILED(HttpStatus.INTERNAL_SERVER_ERROR, "백업 이력 저장에 실패했습니다."),
    BACKUP_HISTORY_UPDATE_FAILED(HttpStatus.INTERNAL_SERVER_ERROR, "백업 이력 업데이트에 실패했습니다."),
    BACKUP_CONTENT_SAVE_FAILED(HttpStatus.INTERNAL_SERVER_ERROR, "백업 파일 정보 저장에 실패했습니다."),
    BACKUP_FILE_SIZE_READ_FAILED(HttpStatus.INTERNAL_SERVER_ERROR, "백업 파일 크기 조회에 실패했습니다."),

    // 대시보드
    INVALID_DATE_RANGE(HttpStatus.BAD_REQUEST, "시작일은 종료일보다 늦을 수 없습니다."),
    INVALID_DATE_TIME_RANGE(HttpStatus.BAD_REQUEST, "시작 일시는 종료 일시보다 늦을 수 없습니다."),
    INVALID_GROUP_BY(HttpStatus.BAD_REQUEST, "지원하지 않는 그룹화 기준입니다."),
    INVALID_STATISTICS_DATE(HttpStatus.BAD_REQUEST, "유효하지 않은 통계 조회 날짜입니다."),
    INVALID_STATISTICS_UNIT(HttpStatus.BAD_REQUEST, "지원하지 않는 통계 집계 단위입니다."),
    HISTORICAL_DATA_INCOMPLETE(HttpStatus.INTERNAL_SERVER_ERROR, "직원 상태를 복원하는 데 필요한 변경 이력이 올바르지 않습니다.");

    private final HttpStatus status;
    private final String message;
}
