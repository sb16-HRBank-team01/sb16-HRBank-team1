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
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import discodeit.hrbank.demo.domain.dashboard.dto.EmployeeHistoricalState;
import discodeit.hrbank.demo.domain.dashboard.dto.EmployeeStatistics;
import discodeit.hrbank.demo.domain.employee.entity.EmployeeStatus;
import discodeit.hrbank.demo.domain.employee.repository.EmployeeRepository;
import discodeit.hrbank.demo.domain.employee.repository.projection.EmployeeStatisticsProjection;
import discodeit.hrbank.demo.domain.history.repository.EmployeeChangeHistoryRepository;
import discodeit.hrbank.demo.domain.history.repository.projection.EmployeeHistoryProjection;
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

        try (Stream<EmployeeHistoryProjection> histories =
                     employeeChangeHistoryRepository.findHistoriesForRestoration(cutoff)) {
            histories.forEachOrdered(history -> applyHistory(states, history));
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

        Map<LocalDate, EmployeeStatistics> results = new HashMap<>();

        try (Stream<EmployeeHistoryProjection> histories =
                     employeeChangeHistoryRepository.findHistoriesForRestoration(earliestCutoff)) {
            Iterator<EmployeeHistoryProjection> iterator = histories.iterator();
            EmployeeHistoryProjection history = iterator.hasNext() ? iterator.next() : null;

            // 다음 기준일에 필요한 첫 이력을 유지하면서 최신순으로 한 번만 읽는다.
            for (LocalDate date : sortedDates) {
                Instant cutoff = getCutoff(date);
                while (history != null && !history.createdAt().isBefore(cutoff)) {
                    applyHistory(states, history);
                    history = iterator.hasNext() ? iterator.next() : null;
                }
                results.put(date, aggregateStatistics(states, registrationDates, date, cutoff));
            }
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

    private void applyHistory(Map<String, EmployeeHistoricalState> states, EmployeeHistoryProjection history) {
        String employeeNumber = history.employeeNumber();

        switch (history.type()) {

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

    private EmployeeHistoricalState restoreBeforeState(EmployeeHistoryProjection history, EmployeeHistoricalState currentState) {
        LocalDate hireDate = currentState != null ? currentState.hireDate() : null;

        EmployeeStatus status = currentState != null ? currentState.status() : null;

        try {
            if (history.hireDateDiffId() != null) {
                hireDate = history.beforeHireDate() == null ? null : LocalDate.parse(history.beforeHireDate());
            }
            if (history.statusDiffId() != null) {
                status = history.beforeStatus() == null ? null : EmployeeStatus.valueOf(history.beforeStatus());
            }

        } catch (DateTimeParseException | IllegalArgumentException e) {
            throw new BusinessLogicException(ExceptionCode.HISTORICAL_DATA_INCOMPLETE, e);
        }

        if (hireDate == null || status == null) {
            throw new BusinessLogicException(ExceptionCode.HISTORICAL_DATA_INCOMPLETE);
        }

        return new EmployeeHistoricalState(history.employeeNumber(), hireDate, status);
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
