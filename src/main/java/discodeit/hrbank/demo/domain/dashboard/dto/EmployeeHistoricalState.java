package discodeit.hrbank.demo.domain.dashboard.dto;

import java.time.LocalDate;

import discodeit.hrbank.demo.domain.employee.entity.EmployeeStatus;

public record EmployeeHistoricalState(
        String employeeNumber,
        LocalDate hireDate,
        EmployeeStatus status
) {

    // 해당 날짜에 집계 대상인지 확인
    public boolean isCountableAt(LocalDate targetDate) {
        return !hireDate.isAfter(targetDate)
                && (status == EmployeeStatus.ACTIVE
                || status == EmployeeStatus.ON_LEAVE);
    }
}
