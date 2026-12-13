package discodeit.hrbank.demo.domain.employee.dto;

import discodeit.hrbank.demo.domain.employee.entity.EmployeeStatus;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import org.springframework.data.domain.Sort;

public record EmployeeSearchRequestDto(String nameOrEmail, String employeeNumber,
                                       String departmentName, String position,
                                       LocalDate hireDateFrom, LocalDate hireDateTo,
                                       EmployeeStatus status, Long idAfter, String cursor, int size,
                                       SortField sortField, Sort.Direction sortDirection) {

    private static final int MAX_PAGE_SIZE = 100;

    public EmployeeSearchRequestDto {
        validatePageSize(size);
        validateHireDateRange(hireDateFrom, hireDateTo);
        validatePagination(idAfter, cursor, sortField);
    }

    public static EmployeeSearchRequestDto fromSearchParameters(String nameOrEmail,
                                                                String employeeNumber,
                                                                String departmentName,
                                                                String position,
                                                                LocalDate hireDateFrom,
                                                                LocalDate hireDateTo, String status,
                                                                Long idAfter, String cursor,
                                                                int size, String sortField,
                                                                String sortDirection) {
        EmployeeStatus employeeStatus = (status == null || status.isBlank()) ?
                null :
                parseStatus(status);

        SortField field = SortField.fromFieldName(sortField);
        Sort.Direction direction = Sort.Direction.fromString(sortDirection);
        if (cursor != null) {
            var decoded = EmployeeCursorCodec.decode(cursor, idAfter, field, direction);
            idAfter = decoded.id();
            cursor = decoded.sortValue();
        }

        return new EmployeeSearchRequestDto(nameOrEmail, employeeNumber, departmentName, position,
                hireDateFrom, hireDateTo, employeeStatus, idAfter, cursor, size, field, direction);
    }

    private static EmployeeStatus parseStatus(String status) {
        try {
            return EmployeeStatus.valueOf(status);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("지원하지 않는 직원 상태입니다.");
        }
    }

    private static void validatePageSize(int size) {
        if (size < 1 || size > MAX_PAGE_SIZE) {
            throw new IllegalArgumentException("size는 1 이상 100 이하여야 합니다.");
        }
    }

    private static void validateHireDateRange(LocalDate from, LocalDate to) {
        if (from != null && to != null && from.isAfter(to)) {
            throw new IllegalArgumentException("입사일 범위가 올바르지 않습니다.");
        }
    }

    private static void validatePagination(Long idAfter, String cursor, SortField sortField) {
        if ((idAfter == null) != (cursor == null)) {
            throw new IllegalArgumentException("cursor와 idAfter는 함께 전달해야 합니다.");
        }
        if (idAfter != null && idAfter <= 0) {
            throw new IllegalArgumentException("idAfter는 양수여야 합니다.");
        }
        if (cursor != null && sortField == SortField.HIRE_DATE) {
            try {
                LocalDate.parse(cursor);   // 입사일 정렬이면 cursor가 날짜 형식이어야 함
            } catch (DateTimeParseException e) {
                throw new IllegalArgumentException("정렬 필드에 맞지 않는 cursor입니다.");
            }
        }
    }

    public boolean isAscending() {
        return sortDirection.isAscending();
    }

    public enum SortField {
        NAME, HIRE_DATE, EMPLOYEE_NUMBER;

        public static SortField fromFieldName(String fieldName) {
            return switch (fieldName) {
                case "name" -> NAME;
                case "hireDate" -> HIRE_DATE;
                case "employeeNumber" -> EMPLOYEE_NUMBER;
                default -> throw new IllegalArgumentException("지원하지 않는 정렬 필드입니다.");
            };
        }
    }

}
