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

    // 부서 관리
    DEPARTMENT_NOT_FOUND(HttpStatus.NOT_FOUND, "존재하지 않는 부서입니다."),
    DEPARTMENT_NAME_DUPLICATED(HttpStatus.BAD_REQUEST, "이미 존재하는 부서명입니다."),
    DEPARTMENT_HAS_EMPLOYEES(HttpStatus.BAD_REQUEST, "소속 직원이 존재하는 부서는 삭제할 수 없습니다."),
    DEPARTMENT_NAME_REQUIRED(HttpStatus.BAD_REQUEST, "부서명은 필수입니다."),
    DEPARTMENT_NAME_TOO_LONG(HttpStatus.BAD_REQUEST, "부서명은 100자 이하여야 합니다."),
    DEPARTMENT_DESCRIPTION_TOO_LONG(HttpStatus.BAD_REQUEST, "부서 설명은 255자 이하여야 합니다."),
    DEPARTMENT_ESTABLISHED_DATE_REQUIRED(HttpStatus.BAD_REQUEST, "설립일은 필수입니다."),
    DEPARTMENT_INVALID_SORT_FIELD(HttpStatus.BAD_REQUEST, "지원하지 않는 정렬 필드입니다."),
    DEPARTMENT_INVALID_SORT_DIRECTION(HttpStatus.BAD_REQUEST, "지원하지 않는 정렬 방향입니다."),
    DEPARTMENT_INVALID_PAGE_SIZE(HttpStatus.BAD_REQUEST, "페이지 크기는 1 이상 100 이하여야 합니다."),
    DEPARTMENT_INVALID_CURSOR_PAIR(HttpStatus.BAD_REQUEST, "cursor와 idAfter는 함께 전달해야 합니다."),
    DEPARTMENT_EMPTY_CURSOR(HttpStatus.BAD_REQUEST, "cursor는 비어 있을 수 없습니다."),
    DEPARTMENT_INVALID_ID_AFTER(HttpStatus.BAD_REQUEST, "idAfter는 양수여야 합니다."),
    DEPARTMENT_INVALID_DATE_CURSOR(HttpStatus.BAD_REQUEST, "설립일 cursor는 yyyy-MM-dd 형식이어야 합니다."),

    // 수정 이력 관리

    // 데이터 백업
    BACKUP_ALREADY_RUNNING(HttpStatus.CONFLICT, "이미 진행중인 백업이 존재합니다."),
    BACKUP_FILE_CREATE_FAILED(HttpStatus.INTERNAL_SERVER_ERROR, "백업 파일 생성에 실패했습니다."),
    BACKUP_TEMP_FILE_DELETE_FAILED(HttpStatus.INTERNAL_SERVER_ERROR, "임시 백업 파일 삭제에 실패했습니다."),
    BACKUP_ERROR_LOG_CREATE_FAILED(HttpStatus.INTERNAL_SERVER_ERROR, "백업 오류 로그 파일 생성에 실패했습니다."),
    BACKUP_HISTORY_NOT_FOUND(HttpStatus.NOT_FOUND, "백업 이력이 존재하지 않습니다."),
    BACKUP_HISTORY_SAVE_FAILED(HttpStatus.INTERNAL_SERVER_ERROR, "백업 이력 저장에 실패했습니다."),
    BACKUP_HISTORY_UPDATE_FAILED(HttpStatus.INTERNAL_SERVER_ERROR, "백업 이력 업데이트에 실패했습니다."),
    BACKUP_CONTENT_SAVE_FAILED(HttpStatus.INTERNAL_SERVER_ERROR, "백업 파일 정보 저장에 실패했습니다."),
    BACKUP_FILE_SIZE_READ_FAILED(HttpStatus.INTERNAL_SERVER_ERROR, "백업 파일 크기 조회에 실패했습니다."),

    // 파일 관리
    INVALID_FILE_ID(HttpStatus.BAD_REQUEST, "Invalid file ID."),
    FILE_NOT_FOUND(HttpStatus.NOT_FOUND, "File not found."),
    FILE_TRANSACTION_REQUIRED(HttpStatus.BAD_REQUEST, "File operation requires a writable transaction."),
    FILE_REQUEST_REQUIRED(HttpStatus.BAD_REQUEST, "File save request is required."),
    INVALID_FILE_REQUEST(HttpStatus.BAD_REQUEST, "Invalid file save request."),
    INVALID_FILE_NAME(HttpStatus.BAD_REQUEST, "Invalid file name."),
    INVALID_FILE_TYPE(HttpStatus.BAD_REQUEST, "Invalid file type."),
    FILE_DATA_REQUIRED(HttpStatus.BAD_REQUEST, "파일 데이터는 필수입니다."),
    STORED_FILE_NOT_FOUND(HttpStatus.NOT_FOUND, "Stored file not found."),
    FILE_SAVE_FAILED(HttpStatus.INTERNAL_SERVER_ERROR, "파일 저장에 실패했습니다."),
    FILE_READ_FAILED(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to read file."),
    FILE_DELETE_FAILED(HttpStatus.INTERNAL_SERVER_ERROR, "파일 삭제에 실패했습니다."),
    FILE_PENDING_DELETION_EXISTS(HttpStatus.INTERNAL_SERVER_ERROR, "A pending deletion already exists."),
    INVALID_STORED_FILE(HttpStatus.INTERNAL_SERVER_ERROR, "Invalid stored file."),
    FILE_TRASH_MOVE_FAILED(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to move file to trash."),
    FILE_RESTORE_NOT_FOUND(HttpStatus.INTERNAL_SERVER_ERROR, "File to restore was not found."),
    FILE_RESTORE_FAILED(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to restore file from trash."),
    FILE_TRASH_DELETE_FAILED(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to delete file from trash."),
    INVALID_TRASH_STORAGE_PATH(HttpStatus.BAD_REQUEST, "Invalid trash storage path."),
    INVALID_FILE_STORAGE_PATH(HttpStatus.BAD_REQUEST, "유효하지 않은 파일 저장 경로입니다."),
    FORBIDDEN_FILE_STORAGE_PATH(HttpStatus.BAD_REQUEST, "허용되지 않는 파일 저장 경로입니다."),
    PROFILE_IMAGE_READ_FAILED(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to read profile image."),

    // 대시보드
    INVALID_DATE_RANGE(HttpStatus.BAD_REQUEST, "시작일은 종료일보다 늦을 수 없습니다."),
    INVALID_DATE_TIME_RANGE(HttpStatus.BAD_REQUEST, "시작 일시는 종료 일시보다 늦을 수 없습니다."),
    INVALID_GROUP_BY(HttpStatus.BAD_REQUEST, "지원하지 않는 그룹화 기준입니다."),
    INVALID_STATISTICS_DATE(HttpStatus.BAD_REQUEST, "유효하지 않은 통계 조회 날짜입니다."),
    HISTORICAL_DATA_INCOMPLETE(HttpStatus.INTERNAL_SERVER_ERROR, "직원 상태를 복원하는 데 필요한 변경 이력이 올바르지 않습니다.");

    private final HttpStatus status;
    private final String message;
}