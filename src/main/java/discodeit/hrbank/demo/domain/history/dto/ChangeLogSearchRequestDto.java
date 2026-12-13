package discodeit.hrbank.demo.domain.history.dto;

import discodeit.hrbank.demo.global.exception.BusinessLogicException;
import discodeit.hrbank.demo.global.exception.ExceptionCode;
import org.springframework.data.domain.Sort;

import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.Locale;

import discodeit.hrbank.demo.domain.history.entity.ChangeType;

public record ChangeLogSearchRequestDto(
        String employeeNumber,
        ChangeType type,
        String memo,
        String ipAddress,
        Instant atFrom,
        Instant atTo,
        Long idAfter,
        String cursor,
        int size,
        SortField sortField,
        Sort.Direction sortDirection
) {
    private static final int MAX_PAGE_SIZE = 100;

    public ChangeLogSearchRequestDto {
        validatePageSize(size);
        validateAtRange(atFrom, atTo);
        validatePagination(idAfter, cursor, sortField);
    }

    public static ChangeLogSearchRequestDto fromSearchParameters(
            String employeeNumber,
            String type,
            String memo,
            String ipAddress,
            Instant atFrom,
            Instant atTo,
            Long idAfter,
            String cursor,
            int size,
            String sortField,
            String sortDirection
    ) {
        return new ChangeLogSearchRequestDto(
                employeeNumber,
                parseChangeType(type),
                memo,
                ipAddress,
                atFrom,
                atTo,
                idAfter,
                cursor,
                size,
                SortField.fromFieldName(sortField),
                parseSortDirection(sortDirection)
        );
    }

    private static ChangeType parseChangeType(String type) {
        if (type == null || type.isBlank() || "ALL".equalsIgnoreCase(type.trim())) {
            return null;
        }
        try {
            return ChangeType.valueOf(type.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("지원하지 않는 이력 유형입니다: " + type);
        }
    }

    private static Sort.Direction parseSortDirection(String sortDirection) {
        try {
            return Sort.Direction.fromString(sortDirection);
        } catch (IllegalArgumentException e) {
            throw new BusinessLogicException(
                    ExceptionCode.CHANGE_LOG_INVALID_SORT_DIRECTION,
                    "지원하지 않는 정렬 방향입니다: " + sortDirection, e);
        }
    }

    private static void validatePageSize(int size) {
        if (size < 1 || size > MAX_PAGE_SIZE) {
            throw new BusinessLogicException(ExceptionCode.CHANGE_LOG_INVALID_PAGE_SIZE);
        }
    }

    private static void validateAtRange(Instant atFrom, Instant atTo) {
        if (atFrom != null && atTo != null && atFrom.isAfter(atTo)) {
            throw new BusinessLogicException(ExceptionCode.INVALID_DATE_TIME_RANGE);
        }
    }

    private static void validatePagination(Long idAfter, String cursor, SortField sortField) {
        if ((idAfter == null) != (cursor == null)) {
            throw new BusinessLogicException(ExceptionCode.CHANGE_LOG_INVALID_CURSOR_PAIR);
        }
        if (idAfter != null && idAfter <= 0) {
            throw new BusinessLogicException(ExceptionCode.CHANGE_LOG_INVALID_ID_AFTER);
        }
        if (cursor != null) {
            validateCursor(cursor, sortField);
        }
    }

    private static void validateCursor(String cursor, SortField sortField) {
        if (sortField == SortField.AT) {
            try {
                Instant.parse(cursor);
            } catch (DateTimeParseException e) {
                throw new BusinessLogicException(
                        ExceptionCode.CHANGE_LOG_INVALID_CURSOR,
                        "정렬 필드(at)에 맞지 않는 cursor 형식입니다.", e);
            }
        } else if (cursor.isBlank()) {
            throw new BusinessLogicException(
                    ExceptionCode.CHANGE_LOG_INVALID_CURSOR,
                    "정렬 필드(ipAddress)에 맞지 않는 cursor 형식입니다.", null);
        }
    }

    public boolean isAscending() {
        return sortDirection.isAscending();
    }

    public enum SortField {
        AT,
        IP_ADDRESS;

        public static SortField fromFieldName(String fieldName) {
            return switch (fieldName) {
                case "at" -> AT;
                case "ipAddress" -> IP_ADDRESS;
                default -> throw new BusinessLogicException(
                        ExceptionCode.CHANGE_LOG_INVALID_SORT_FIELD,
                        "지원하지 않는 정렬 필드입니다: " + fieldName,
                        null
                );
            };
        }
    }
}
