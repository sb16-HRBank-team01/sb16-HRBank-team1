package discodeit.hrbank.demo.domain.history.dto;

import org.springframework.data.domain.Sort;

import java.time.Instant;
import java.time.format.DateTimeParseException;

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
        ChangeType changeType = (type == null || type.isBlank())
                ? null
                : parseChangeType(type);

        return new ChangeLogSearchRequestDto(
                employeeNumber,
                changeType,
                memo,
                ipAddress,
                atFrom,
                atTo,
                idAfter,
                cursor,
                size,
                SortField.fromFieldName(sortField),
                Sort.Direction.fromString(sortDirection)
        );
    }

    private static ChangeType parseChangeType(String type) {
        try {
            return ChangeType.valueOf(type.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("지원하지 않는 이력 유형입니다: " + type);
        }
    }

    private static void validatePageSize(int size) {
        if (size < 1 || size > MAX_PAGE_SIZE) {
            throw new IllegalArgumentException("size는 1 이상 100 이하여야 합니다.");
        }
    }

    private static void validateAtRange(Instant atFrom, Instant atTo) {
        if (atFrom != null && atTo != null && atFrom.isAfter(atTo)) {
            throw new IllegalArgumentException("수정 일시 범위가 올바르지 않습니다.");
        }
    }

    private static void validatePagination(Long idAfter, String cursor, SortField sortField) {
        if ((idAfter == null) != (cursor == null)) {
            throw new IllegalArgumentException("cursor와 idAfter는 함께 전달해야 합니다.");
        }
        if (idAfter != null && idAfter <= 0) {
            throw new IllegalArgumentException("idAfter는 양수여야 합니다.");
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
                throw new IllegalArgumentException("정렬 필드(at)에 맞지 않는 cursor 형식입니다.");
            }
        } else if (cursor.isBlank()) {
            throw new IllegalArgumentException("정렬 필드(ipAddress)에 맞지 않는 cursor 형식입니다.");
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
                default -> throw new IllegalArgumentException("지원하지 않는 정렬 필드입니다: " + fieldName);
            };
        }
    }
}
