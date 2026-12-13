package discodeit.hrbank.demo.domain.dashboard.service;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import discodeit.hrbank.demo.domain.dashboard.dto.EmployeeHistoricalState;
import discodeit.hrbank.demo.domain.dashboard.dto.EmployeeStatistics;
import discodeit.hrbank.demo.domain.employee.entity.EmployeeStatus;
import discodeit.hrbank.demo.domain.employee.repository.EmployeeRepository;
import discodeit.hrbank.demo.domain.employee.repository.projection.EmployeeStatisticsProjection;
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

    private static final int BATCH_SIZE = 500;

    private final EmployeeRepository employeeRepository;
    private final EmployeeChangeHistoryRepository employeeChangeHistoryRepository;

    public long countEmployeesAt(LocalDate targetDate) {
        return restoreEmployeesAt(targetDate).stream().filter(employee -> employee.isCountableAt(targetDate)).count();
    }

    public List<EmployeeHistoricalState> restoreEmployeesAt(LocalDate targetDate) {
        validateTargetDate(targetDate);

        Instant cutoff = getCutoff(targetDate);

        Map<String, EmployeeHistoricalState> states = new HashMap<>();
        Map<String, Instant> registrationDates = new HashMap<>();

        initializeEmployeeStates(states, registrationDates);

        List<EmployeeChangeHistory> histories = employeeChangeHistoryRepository.findHistoriesForRestoration(cutoff);

        for (EmployeeChangeHistory history : histories) {
            applyHistory(states, history);
        }

        return states.values().stream().filter(employee -> isRegisteredBefore(employee.employeeNumber(), registrationDates, cutoff)).toList();
    }

    public Map<LocalDate, EmployeeStatistics> aggregateStatisticsBetween(LocalDate startDate, LocalDate endDate) {
        validateTargetDate(startDate);
        validateTargetDate(endDate);

        if (startDate.isAfter(endDate)) {
            throw new BusinessLogicException(ExceptionCode.INVALID_DATE_RANGE);
        }

        List<LocalDate> targetDates = startDate.datesUntil(endDate.plusDays(1)).toList();

        return aggregateStatisticsAtDates(targetDates);
    }

    public Map<LocalDate, EmployeeStatistics> aggregateStatisticsAtDates(List<LocalDate> targetDates) {
        if (targetDates == null) {
            throw new BusinessLogicException(ExceptionCode.INVALID_STATISTICS_DATE);
        }

        if (targetDates.isEmpty()) {
            return Map.of();
        }

        targetDates.forEach(this::validateTargetDate);

        List<LocalDate> sortedDates = targetDates.stream().distinct().sorted(Comparator.reverseOrder()).toList();

        Map<String, EmployeeHistoricalState> states = new HashMap<>();
        Map<String, Instant> registrationDates = new HashMap<>();

        initializeEmployeeStates(states, registrationDates);

        LocalDate earliestDate = sortedDates.get(sortedDates.size() - 1);

        Instant earliestCutoff = getCutoff(earliestDate);

        List<EmployeeChangeHistory> histories = employeeChangeHistoryRepository.findHistoriesForRestoration(earliestCutoff);

        Map<LocalDate, EmployeeStatistics> results = new HashMap<>();

        int historyIndex = 0;

        for (LocalDate date : sortedDates) {

            Instant cutoff = getCutoff(date);

            while (historyIndex < histories.size()) {

                EmployeeChangeHistory history = histories.get(historyIndex);

                if (history.getCreatedAt().isBefore(cutoff)) {
                    break;
                }

                applyHistory(states, history);
                historyIndex++;
            }

            results.put(date, aggregateStatistics(states, registrationDates, date, cutoff));
        }

        return results;
    }

    private void initializeEmployeeStates(
            Map<String, EmployeeHistoricalState> states,
            Map<String, Instant> registrationDates
    ) {
        Pageable pageable = PageRequest.of(0, BATCH_SIZE);

        String lastEmployeeNumber = null;

        while (true) {

            List<EmployeeStatisticsProjection> employees =
                    employeeRepository.findStatisticsBatch(
                            lastEmployeeNumber,
                            pageable
                    );

            if (employees.isEmpty()) {
                break;
            }

            for (EmployeeStatisticsProjection employee : employees) {

                if (employee.createdAt() == null
                        || employee.hireDate() == null
                        || employee.status() == null) {
                    throw new BusinessLogicException(
                            ExceptionCode.HISTORICAL_DATA_INCOMPLETE
                    );
                }

                String employeeNumber = employee.employeeNumber();

                states.put(
                        employeeNumber,
                        new EmployeeHistoricalState(
                                employeeNumber,
                                employee.hireDate(),
                                employee.status()
                        )
                );

                registrationDates.put(
                        employeeNumber,
                        employee.createdAt()
                );
            }

            if (employees.size() < BATCH_SIZE) {
                break;
            }

            lastEmployeeNumber = employees
                    .get(employees.size() - 1)
                    .employeeNumber();
        }
    }

    private void applyHistory(Map<String, EmployeeHistoricalState> states, EmployeeChangeHistory history) {
        String employeeNumber = history.getEmployeeNumber();

        switch (history.getType()) {

            case CREATED -> states.remove(employeeNumber);

            case UPDATED -> {

                EmployeeHistoricalState currentState = states.get(employeeNumber);

                if (currentState == null) {
                    throw new BusinessLogicException(ExceptionCode.HISTORICAL_DATA_INCOMPLETE);
                }

                states.put(employeeNumber, restoreBeforeState(history, currentState));
            }

            case DELETED -> states.put(employeeNumber, restoreBeforeState(history, null));
        }
    }

    private EmployeeStatistics aggregateStatistics(Map<String, EmployeeHistoricalState> states, Map<String, Instant> registrationDates, LocalDate targetDate, Instant cutoff) {
        long totalEmployees = 0;
        long activeEmployees = 0;
        long resignedEmployees = 0;

        for (EmployeeHistoricalState employee : states.values()) {

            if (!isRegisteredBefore(employee.employeeNumber(), registrationDates, cutoff)) {
                continue;
            }

            if (employee.hireDate().isAfter(targetDate)) {
                continue;
            }

            totalEmployees++;

            switch (employee.status()) {

                case ACTIVE -> activeEmployees++;

                case RESIGNED -> resignedEmployees++;

                case ON_LEAVE -> {
                }
            }
        }

        return new EmployeeStatistics(totalEmployees, activeEmployees, resignedEmployees);
    }

    private boolean isRegisteredBefore(String employeeNumber, Map<String, Instant> registrationDates, Instant cutoff) {
        Instant registeredAt = registrationDates.get(employeeNumber);

        return registeredAt == null || registeredAt.isBefore(cutoff);
    }

    private EmployeeHistoricalState restoreBeforeState(EmployeeChangeHistory history, EmployeeHistoricalState currentState) {
        LocalDate hireDate = currentState != null ? currentState.hireDate() : null;

        EmployeeStatus status = currentState != null ? currentState.status() : null;

        try {
            for (DiffLog diff : history.getDiffLogs()) {

                String beforeValue = diff.getBeforeValue();

                switch (diff.getPropertyName()) {

                    case "hireDate" ->
                            hireDate = beforeValue != null ? LocalDate.parse(beforeValue) : null;

                    case "status" ->
                            status = beforeValue != null ? EmployeeStatus.valueOf(beforeValue) : null;

                    default -> {
                    }
                }
            }

        } catch (DateTimeParseException | IllegalArgumentException e) {
            throw new BusinessLogicException(ExceptionCode.HISTORICAL_DATA_INCOMPLETE, e);
        }

        if (hireDate == null || status == null) {
            throw new BusinessLogicException(ExceptionCode.HISTORICAL_DATA_INCOMPLETE);
        }

        return new EmployeeHistoricalState(history.getEmployeeNumber(), hireDate, status);
    }

    private Instant getCutoff(LocalDate targetDate) {
        return targetDate.plusDays(1).atStartOfDay(SEOUL).toInstant();
    }

    private void validateTargetDate(LocalDate targetDate) {
        if (targetDate == null || targetDate.isAfter(LocalDate.now(SEOUL))) {
            throw new BusinessLogicException(ExceptionCode.INVALID_STATISTICS_DATE);
        }
    }
}
