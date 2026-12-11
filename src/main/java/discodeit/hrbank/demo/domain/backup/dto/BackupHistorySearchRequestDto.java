package discodeit.hrbank.demo.domain.backup.dto;

import discodeit.hrbank.demo.domain.backup.entity.BackupHistoryStatus;
import org.springframework.data.domain.Sort;

import java.time.Instant;
import java.time.format.DateTimeParseException;

public record BackupHistorySearchRequestDto(
        String worker,
        BackupHistoryStatus status,
        Instant startedAtFrom,
        Instant startedAtTo,
        Long idAfter,
        String cursor,
        Integer size,
        SortField sortField,
        Sort.Direction sortDirection) {
    private static final int MAX_PAGE_SIZE = 100;

    // 종료 시간이 없는 데이터의 커서를 실제 null과 구분하기 위해 사용한다.
    public static final String NULL_CURSOR = "null";

    public enum SortField {
        STARTED_AT, ENDED_AT, STATUS;

        public static SortField fromFieldName(String fieldName) {
            return switch (fieldName) {
                case "startedAt" -> STARTED_AT;
                case "endedAt" -> ENDED_AT;
                case "status" -> STATUS;
                default -> throw new IllegalArgumentException("지원하지 않는 정렬 필드입니다.");
            };
        }
    }

    public BackupHistorySearchRequestDto {
        if (size == null || size <= 0) {
            size = 10;
        }
        if (sortField == null) {
            sortField = SortField.STARTED_AT;
        }
        if (sortDirection == null) {
            sortDirection = Sort.Direction.DESC;
        }
        validatePageSize(size);
        validateStartedAtRange(startedAtFrom, startedAtTo);
        validatePagination(idAfter, cursor, sortField);
    }

    public static BackupHistorySearchRequestDto fromSearchParameters(BackupHistorySearchRequestDto requestDto) {
        String worker = requestDto.worker();
        BackupHistoryStatus status = requestDto.status();
        Instant startedAtFrom = requestDto.startedAtFrom();
        Instant startedAtTo = requestDto.startedAtTo();
        Long idAfter = requestDto.idAfter();
        String cursor = requestDto.cursor();
        int size = requestDto.size();
        SortField sortField = requestDto.sortField();
        Sort.Direction sortDirection = requestDto.sortDirection();

        BackupHistoryStatus backupStatus = status == null || status.toString().isBlank()
                ? null
                : status;

        return new BackupHistorySearchRequestDto(
                worker,
                backupStatus,
                startedAtFrom,
                startedAtTo,
                idAfter,
                cursor,
                size,
                sortField,
                sortDirection
        );
    }

    private static void validatePageSize(int size) {
        if (size < 1 || size > MAX_PAGE_SIZE) {
            throw new IllegalArgumentException("size는 1 이상 100 이하여야 합니다.");
        }
    }

    private static void validateStartedAtRange(Instant startedAtFrom, Instant startedAtTo) {
        if (startedAtFrom != null && startedAtTo != null && startedAtFrom.isAfter(startedAtTo)) {
            throw new IllegalArgumentException("시작 시간 범위가 올바르지 않습니다.");
        }
    }

    private static void validatePagination(Long idAfter, String cursor, SortField sortField) {
        // 동일한 정렬 값을 가진 데이터를 구분하기 위해 두 값을 함께 전달받는다.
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
        try {
            switch (sortField) {
                case STARTED_AT -> Instant.parse(cursor);

                case ENDED_AT -> {
                    if (!NULL_CURSOR.equals(cursor)) {
                        Instant.parse(cursor);
                    }
                }

                case STATUS -> BackupHistoryStatus.valueOf(cursor);
            }
        } catch (DateTimeParseException | IllegalArgumentException e) {
            throw new IllegalArgumentException("정렬 필드에 맞지 않는 cursor입니다.");
        }
    }

    public boolean isAscending() {
        return sortDirection.isAscending();
    }
}