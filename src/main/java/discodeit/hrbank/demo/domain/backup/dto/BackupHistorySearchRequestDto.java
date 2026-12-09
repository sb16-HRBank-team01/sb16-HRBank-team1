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
        int size,
        SortField sortField,
        Sort.Direction sortDirection
) {
    private static final int MAX_PAGE_SIZE = 100;

    public static final String NULL_CURSOR = "null";

    public enum SortField {
        STARTED_AT,
        ENDED_AT,
        STATUS;

        public static SortField from(String value) {
            return switch (value) {
                case "startedAt" -> STARTED_AT;
                case "endedAt" -> ENDED_AT;
                case "status" -> STATUS;
                default -> throw new IllegalArgumentException(
                        "지원하지 않는 정렬 필드입니다."
                );
            };
        }
    }

    public BackupHistorySearchRequestDto {
        if (size < 1 || size > MAX_PAGE_SIZE) {
            throw new IllegalArgumentException(
                    "size는 1 이상 100 이하여야 합니다."
            );
        }

        if (startedAtFrom != null
                && startedAtTo != null
                && startedAtFrom.isAfter(startedAtTo)) {
            throw new IllegalArgumentException(
                    "시작 시간 범위가 올바르지 않습니다."
            );
        }

        if ((idAfter == null) != (cursor == null)) {
            throw new IllegalArgumentException(
                    "cursor와 idAfter는 함께 전달해야 합니다."
            );
        }

        if (idAfter != null && idAfter <= 0) {
            throw new IllegalArgumentException(
                    "idAfter는 양수여야 합니다."
            );
        }

        if (cursor != null) {
            validateCursor(cursor, sortField);
        }
    }

    public static BackupHistorySearchRequestDto from(
            String worker,
            String status,
            Instant startedAtFrom,
            Instant startedAtTo,
            Long idAfter,
            String cursor,
            int size,
            String sortField,
            String sortDirection
    ) {
        BackupHistoryStatus parsedStatus =
                status == null || status.isBlank()
                        ? null
                        : BackupHistoryStatus.valueOf(status);

        return new BackupHistorySearchRequestDto(
                worker,
                parsedStatus,
                startedAtFrom,
                startedAtTo,
                idAfter,
                cursor,
                size,
                SortField.from(sortField),
                Sort.Direction.fromString(sortDirection)
        );
    }

    private static void validateCursor(
            String cursor,
            SortField sortField
    ) {
        try {
            switch (sortField) {
                case STARTED_AT -> Instant.parse(cursor);

                case ENDED_AT -> {
                    if (!NULL_CURSOR.equals(cursor)) {
                        Instant.parse(cursor);
                    }
                }

                case STATUS ->
                        BackupHistoryStatus.valueOf(cursor);
            }
        } catch (DateTimeParseException | IllegalArgumentException e) {
            throw new IllegalArgumentException(
                    "정렬 필드에 맞지 않는 cursor입니다."
            );
        }
    }

    public boolean isAscending() {
        return sortDirection.isAscending();
    }
}