package discodeit.hrbank.demo.domain.dashboard.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import discodeit.hrbank.demo.domain.dashboard.dto.EmployeeHistoricalState;
import discodeit.hrbank.demo.domain.dashboard.dto.EmployeeStatistics;
import discodeit.hrbank.demo.domain.employee.entity.Employee;
import discodeit.hrbank.demo.domain.employee.entity.EmployeeStatus;
import discodeit.hrbank.demo.domain.employee.repository.EmployeeRepository;
import discodeit.hrbank.demo.domain.history.entity.DiffLog;
import discodeit.hrbank.demo.domain.history.entity.EmployeeChangeHistory;
import discodeit.hrbank.demo.domain.history.repository.EmployeeChangeHistoryRepository;
import discodeit.hrbank.demo.global.exception.BusinessLogicException;
import discodeit.hrbank.demo.global.exception.ExceptionCode;
import lombok.RequiredArgsConstructor;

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

        Instant cutoff = getCutoff(targetDate);

        Map<String, EmployeeHistoricalState> states = new HashMap<>();
        Map<String, Instant> registrationDates = new HashMap<>();

        // 현재 직원 정보를 초기 상태로 저장
        initializeEmployeeStates(states, registrationDates);

        // 집계 기준 시점 이후의 변경 이력을 최신순으로 조회
        List<EmployeeChangeHistory> histories =
                employeeChangeHistoryRepository
                        .findHistoriesForRestoration(cutoff);

        // 변경 이력을 역순으로 적용
        for (EmployeeChangeHistory history : histories) {
            applyHistory(states, history);
        }

        // 집계 기준 시점 이후 등록된 직원 제외
        return states.values().stream()
                .filter(employee -> isRegisteredBefore(
                        employee.employeeNumber(),
                        registrationDates,
                        cutoff
                ))
                .toList();
    }

    // 기간별 직원 통계 일괄 집계
    public Map<LocalDate, EmployeeStatistics> aggregateStatisticsBetween(
            LocalDate startDate,
            LocalDate endDate
    ) {
        validateTargetDate(startDate);
        validateTargetDate(endDate);

        if (startDate.isAfter(endDate)) {
            throw new BusinessLogicException(
                    ExceptionCode.INVALID_DATE_RANGE
            );
        }

        Map<String, EmployeeHistoricalState> states = new HashMap<>();
        Map<String, Instant> registrationDates = new HashMap<>();

        // 현재 직원 정보 일괄 조회
        initializeEmployeeStates(states, registrationDates);

        Instant earliestCutoff = getCutoff(startDate);

        // 복원에 필요한 변경 이력 일괄 조회
        List<EmployeeChangeHistory> histories =
                employeeChangeHistoryRepository
                        .findHistoriesForRestoration(earliestCutoff);

        Map<LocalDate, EmployeeStatistics> results = new HashMap<>();

        int historyIndex = 0;

        // 최신 날짜부터 과거 날짜 방향으로 집계
        for (LocalDate date = endDate;
             !date.isBefore(startDate);
             date = date.minusDays(1)) {

            Instant cutoff = getCutoff(date);

            // 변경 이력을 한 번씩만 역적용
            while (historyIndex < histories.size()) {

                EmployeeChangeHistory history =
                        histories.get(historyIndex);

                if (history.getCreatedAt().isBefore(cutoff)) {
                    break;
                }

                applyHistory(states, history);
                historyIndex++;
            }

            // 날짜별 직원 상태 목록 대신 집계 결과만 저장
            results.put(
                    date,
                    aggregateStatistics(
                            states,
                            registrationDates,
                            date,
                            cutoff
                    )
            );
        }

        return results;
    }

    // 현재 직원 정보를 초기 상태로 저장
    private void initializeEmployeeStates(
            Map<String, EmployeeHistoricalState> states,
            Map<String, Instant> registrationDates
    ) {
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

            registrationDates.put(
                    employee.getEmployeeNumber(),
                    employee.getCreatedAt()
            );
        }
    }

    // 변경 이력을 역순으로 적용
    private void applyHistory(
            Map<String, EmployeeHistoricalState> states,
            EmployeeChangeHistory history
    ) {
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

    // 특정 날짜의 직원 통계 집계
    private EmployeeStatistics aggregateStatistics(
            Map<String, EmployeeHistoricalState> states,
            Map<String, Instant> registrationDates,
            LocalDate targetDate,
            Instant cutoff
    ) {
        long totalEmployees = 0;
        long activeEmployees = 0;
        long resignedEmployees = 0;

        for (EmployeeHistoricalState employee : states.values()) {

            // 집계 기준 시점 이후 등록된 직원 제외
            if (!isRegisteredBefore(
                    employee.employeeNumber(),
                    registrationDates,
                    cutoff
            )) {
                continue;
            }

            // 집계 기준 이후 입사한 직원 제외
            if (employee.hireDate().isAfter(targetDate)) {
                continue;
            }

            totalEmployees++;

            switch (employee.status()) {

                case ACTIVE -> activeEmployees++;

                case RESIGNED -> resignedEmployees++;

                case ON_LEAVE -> {
                    // 전체 직원 수에만 포함
                }
            }
        }

        return new EmployeeStatistics(
                totalEmployees,
                activeEmployees,
                resignedEmployees
        );
    }

    // 집계 기준 시점 이전 등록 여부 확인
    private boolean isRegisteredBefore(
            String employeeNumber,
            Map<String, Instant> registrationDates,
            Instant cutoff
    ) {
        Instant registeredAt =
                registrationDates.get(employeeNumber);

        return registeredAt == null
                || registeredAt.isBefore(cutoff);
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

    // 집계 기준 시점 계산
    private Instant getCutoff(LocalDate targetDate) {
        return targetDate.plusDays(1)
                .atStartOfDay(SEOUL)
                .toInstant();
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
