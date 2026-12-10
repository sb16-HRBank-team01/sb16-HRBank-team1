package discodeit.hrbank.demo.global.exception;

import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.NoSuchElementException;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    // 404: 없는 부서
    @ExceptionHandler(NoSuchElementException.class)
    public ResponseEntity<ErrorResponse> handleNotFound(NoSuchElementException e) {
        return build(HttpStatus.NOT_FOUND, e.getMessage(), null);
    }

    // 400: 이메일 중복
    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<ErrorResponse> handleBadRequest(IllegalStateException e) {
        return build(HttpStatus.BAD_REQUEST, e.getMessage(), null);
    }

    // 400: JSON/날짜 형식 오류
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleNotReadable(HttpMessageNotReadableException e) {
        return build(HttpStatus.BAD_REQUEST, "요청 형식이 올바르지 않습니다.",
                e.getMostSpecificCause().getMessage());
    }

    // 400: 필수값 누락, UNIQUE 충돌
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorResponse> handleDataIntegrity(DataIntegrityViolationException e) {
        log.warn("DB 제약 조건 위반", e);
        return build(HttpStatus.BAD_REQUEST, "필수값이 누락되었거나 중복된 값입니다.", null);
    }

    // 400: 잘못된 요청 파라미터 및 유효하지 않은 범위
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorResponse> handleIllegalArgument(IllegalArgumentException e) {
        return build(HttpStatus.BAD_REQUEST, e.getMessage(), null);
    }

    // 400: 요청 파라미터 타입 및 형식 오류
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> handleTypeMismatch(MethodArgumentTypeMismatchException e) {
        return build(
                HttpStatus.BAD_REQUEST,
                "요청 파라미터 형식이 올바르지 않습니다.",
                e.getName()
        );
    }

    // 500: 그 외
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleUnexpected(Exception e) {
        log.error("처리되지 않은 예외", e);
        return build(HttpStatus.INTERNAL_SERVER_ERROR, "서버 내부 오류가 발생했습니다.", null);
    }

    private ResponseEntity<ErrorResponse> build(HttpStatus status, String message, String details) {
        return ResponseEntity.status(status)
                .body(ErrorResponse.of(status.value(), message, details));
    }
}