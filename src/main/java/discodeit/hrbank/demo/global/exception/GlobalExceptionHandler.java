package discodeit.hrbank.demo.global.exception;

import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.NoSuchElementException;
import java.util.stream.Collectors;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    // 커스텀 비즈니스 예외 처리
    @ExceptionHandler(BusinessLogicException.class)
    public ResponseEntity<ErrorResponse> handleBusinessLogicException(
            BusinessLogicException e
    ) {
        ExceptionCode exceptionCode = e.getExceptionCode();

        if (exceptionCode.getStatus().is5xxServerError()) {
            log.error("서버 내부 오류 발생: {}", exceptionCode.name(), e);
            return build(exceptionCode, null);
        }

        return build(exceptionCode, e.getDetails());
    }

    // 404: 존재하지 않는 리소스
    @ExceptionHandler(NoSuchElementException.class)
    public ResponseEntity<ErrorResponse> handleNotFound(
            NoSuchElementException e
    ) {
        return build(HttpStatus.NOT_FOUND, e.getMessage(), null);
    }

    // 404: 존재하지 않는 정적 리소스
    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ErrorResponse> handleNoResourceFound(
            NoResourceFoundException e
    ) {
        return build(
                HttpStatus.NOT_FOUND,
                "Resource not found.",
                null
        );
    }

    // 400: 유효하지 않은 상태
    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<ErrorResponse> handleBadRequest(
            IllegalStateException e
    ) {
        return build(HttpStatus.BAD_REQUEST, e.getMessage(), null);
    }

    // 400: JSON 및 날짜 형식 오류
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleNotReadable(
            HttpMessageNotReadableException e
    ) {
        Throwable cause = e.getCause();

        while (cause != null) {
            if (cause instanceof BusinessLogicException exception
                    && exception.getExceptionCode()
                    == ExceptionCode.INVALID_REQUEST_BODY) {
                return handleBusinessLogicException(exception);
            }

            if (cause == cause.getCause()) {
                break;
            }

            cause = cause.getCause();
        }

        return build(ExceptionCode.INVALID_REQUEST_BODY, null);
    }

    // 400: 요청 DTO 유효성 검사 실패
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidation(
            MethodArgumentNotValidException e
    ) {
        String details = e.getBindingResult()
                .getFieldErrors()
                .stream()
                .map(error -> error.getField() + ": "
                        + error.getDefaultMessage())
                .distinct()
                .sorted()
                .collect(Collectors.joining(", "));

        return build(ExceptionCode.INVALID_REQUEST, details);
    }

    // 400: 데이터베이스 제약 조건 위반
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorResponse> handleDataIntegrity(
            DataIntegrityViolationException e
    ) {
        log.warn("DB 제약 조건 위반", e);
        return build(ExceptionCode.DATA_INTEGRITY_VIOLATION, null);
    }

    // 400: 잘못된 요청 파라미터 및 유효하지 않은 범위
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorResponse> handleIllegalArgument(
            IllegalArgumentException e
    ) {
        return build(HttpStatus.BAD_REQUEST, e.getMessage(), null);
    }

    // 400: 요청 파라미터 타입 및 형식 오류
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> handleTypeMismatch(
            MethodArgumentTypeMismatchException e
    ) {
        return build(ExceptionCode.INVALID_PARAMETER_TYPE, e.getName());
    }

    // 500: 처리되지 않은 예외
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleUnexpected(
            Exception e
    ) {
        log.error("처리되지 않은 예외", e);
        return build(ExceptionCode.INTERNAL_SERVER_ERROR, null);
    }

    // ExceptionCode 기반 예외 응답 생성
    private ResponseEntity<ErrorResponse> build(
            ExceptionCode exceptionCode,
            String details
    ) {
        return build(
                exceptionCode.getStatus(),
                exceptionCode.getMessage(),
                details
        );
    }

    // HTTP 상태 코드 기반 예외 응답 생성
    private ResponseEntity<ErrorResponse> build(
            HttpStatus status,
            String message,
            String details
    ) {
        return ResponseEntity.status(status)
                .body(ErrorResponse.of(status.value(), message, details));
    }
}