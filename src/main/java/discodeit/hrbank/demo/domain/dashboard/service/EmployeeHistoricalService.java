package discodeit.hrbank.demo.domain.dashboard.service;

import discodeit.hrbank.demo.domain.dashboard.dto.EmployeeHistoricalState;
import discodeit.hrbank.demo.domain.employee.entity.Employee;
import discodeit.hrbank.demo.domain.employee.entity.EmployeeStatus;
import discodeit.hrbank.demo.domain.employee.repository.EmployeeRepository;
import discodeit.hrbank.demo.domain.history.entity.DiffLog;
import discodeit.hrbank.demo.domain.history.entity.EmployeeChangeHistory;
import discodeit.hrbank.demo.domain.history.repository.EmployeeChangeHistoryRepository;
import discodeit.hrbank.demo.global.exception.BusinessLogicException;
import discodeit.hrbank.demo.global.exception.ExceptionCode;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
public class EmployeeHistoricalService {

    private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");

    private final EmployeeRepository employeeRepository;
    private final EmployeeChangeHistoryRepository employeeChangeHistoryRepository;

    // 특정 날짜의 직원 수 집계
    public long countEmployeesAt(LocalDate targetDate) {
        return restoreEmployeesAt(targetDate).stream()
                .filter(employee -> employee.isCountableAt(targetDate))
                .count();
    }

    // 특정 날짜의 직원 상태 복원
    public List<EmployeeHistoricalState> restoreEmployeesAt(
            LocalDate targetDate
    ) {
        validateTargetDate(targetDate);

        Instant cutoff = targetDate.plusDays(1)
                .atStartOfDay(SEOUL)
                .toInstant();

        Map<String, EmployeeHistoricalState> states = new HashMap<>();
        Set<String> registeredAfterTarget = new HashSet<>();

        // 현재 직원 정보를 초기 상태로 저장
        for (Employee employee : employeeRepository.findAll()) {

            if (employee.getCreatedAt() == null
                    || employee.getHireDate() == null
                    || employee.getStatus() == null) {
                throw new BusinessLogicException(
                        ExceptionCode.HISTORICAL_DATA_INCOMPLETE
                );
            }

            states.put(
                    employee.getEmployeeNumber(),
                    new EmployeeHistoricalState(
                            employee.getEmployeeNumber(),
                            employee.getHireDate(),
                            employee.getStatus()
                    )
            );

            // 집계 기준 시점 이후 등록된 직원
            if (!employee.getCreatedAt().isBefore(cutoff)) {
                registeredAfterTarget.add(employee.getEmployeeNumber());
            }
        }

        // 집계 기준 시점 이후의 변경 이력을 최신순으로 조회
        List<EmployeeChangeHistory> histories =
                employeeChangeHistoryRepository
                        .findHistoriesForRestoration(cutoff);

        // 변경 이력을 역순으로 적용
        for (EmployeeChangeHistory history : histories) {
            String employeeNumber = history.getEmployeeNumber();

            switch (history.getType()) {

                // 등록 이전에는 존재하지 않았으므로 제거
                case CREATED -> states.remove(employeeNumber);

                // 수정 이전의 직원 상태 복원
                case UPDATED -> {
                    EmployeeHistoricalState currentState =
                            states.get(employeeNumber);

                    if (currentState == null) {
                        throw new BusinessLogicException(
                                ExceptionCode.HISTORICAL_DATA_INCOMPLETE
                        );
                    }

                    states.put(
                            employeeNumber,
                            restoreBeforeState(history, currentState)
                    );
                }

                // 삭제 이전의 직원 상태 복원
                case DELETED -> states.put(
                        employeeNumber,
                        restoreBeforeState(history, null)
                );
            }
        }

        // 등록 이력이 없는 기존 데이터도 등록 시각을 기준으로 제외
        registeredAfterTarget.forEach(states::remove);

        return List.copyOf(states.values());
    }

    // 변경 전 값을 활용하여 직원 상태 복원
    private EmployeeHistoricalState restoreBeforeState(
            EmployeeChangeHistory history,
            EmployeeHistoricalState currentState
    ) {
        LocalDate hireDate = currentState != null
                ? currentState.hireDate()
                : null;

        EmployeeStatus status = currentState != null
                ? currentState.status()
                : null;

        try {
            for (DiffLog diff : history.getDiffLogs()) {

                String beforeValue = diff.getBeforeValue();

                switch (diff.getPropertyName()) {

                    case "hireDate" -> hireDate = beforeValue != null
                            ? LocalDate.parse(beforeValue)
                            : null;

                    case "status" -> status = beforeValue != null
                            ? EmployeeStatus.valueOf(beforeValue)
                            : null;

                    default -> {
                        // 집계에 필요하지 않은 변경 항목은 제외
                    }
                }
            }

        } catch (DateTimeParseException | IllegalArgumentException e) {
            throw new BusinessLogicException(
                    ExceptionCode.HISTORICAL_DATA_INCOMPLETE, e
            );
        }

        if (hireDate == null || status == null) {
            throw new BusinessLogicException(
                    ExceptionCode.HISTORICAL_DATA_INCOMPLETE
            );
        }

        return new EmployeeHistoricalState(
                history.getEmployeeNumber(),
                hireDate,
                status
        );
    }

    // 집계 날짜 검증
    private void validateTargetDate(LocalDate targetDate) {
        if (targetDate == null
                || targetDate.isAfter(LocalDate.now(SEOUL))) {
            throw new BusinessLogicException(
                    ExceptionCode.INVALID_STATISTICS_DATE
            );
        }
    }
}
