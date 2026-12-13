package discodeit.hrbank.demo.global.exception;

import lombok.Getter;

@Getter
public class BusinessLogicException extends RuntimeException {

    private final ExceptionCode exceptionCode;
    private final String details;

    public BusinessLogicException(ExceptionCode exceptionCode) {
        this(exceptionCode, null, null);
    }

    public BusinessLogicException(ExceptionCode exceptionCode, Throwable cause) {
        this(exceptionCode, null, cause);
    }

    public BusinessLogicException(
            ExceptionCode exceptionCode,
            String details,
            Throwable cause
    ) {
        super(exceptionCode.getMessage(), cause);
        this.exceptionCode = exceptionCode;
        this.details = details;
    }
}