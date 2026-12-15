package discodeit.hrbank.demo.domain.dashboard.service;

import discodeit.hrbank.demo.domain.dashboard.dto.EmployeeHistoricalState;
import discodeit.hrbank.demo.domain.dashboard.dto.EmployeeStatistics;
import discodeit.hrbank.demo.domain.employee.entity.EmployeeStatus;
import discodeit.hrbank.demo.domain.employee.repository.EmployeeRepository;
import discodeit.hrbank.demo.domain.employee.repository.projection.EmployeeStatisticsProjection;
import discodeit.hrbank.demo.domain.history.entity.ChangeType;
import discodeit.hrbank.demo.domain.history.repository.EmployeeChangeHistoryRepository;
import discodeit.hrbank.demo.domain.history.repository.projection.EmployeeHistoryProjection;
import discodeit.hrbank.demo.global.exception.BusinessLogicException;
import discodeit.hrbank.demo.global.exception.ExceptionCode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
public class EmployeeHistoricalService {

    private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");

    private static final int BATCH_SIZE = 500;

    private final EmployeeRepository employeeRepository;
    private final EmployeeChangeHistoryRepository employeeChangeHistoryRepository;

    public long countEmployeesAt(LocalDate targetDate) {
        validateTargetDate(targetDate);
        return aggregateStatisticsAtDates(List.of(targetDate)).get(targetDate).countableEmployees();
    }

    public List<EmployeeHistoricalState> restoreEmployeesAt(LocalDate targetDate) {
        validateTargetDate(targetDate);
        List<EmployeeHistoricalState> restored = new ArrayList<>();
        replay(List.of(targetDate), ReplayMode.AUDIT, (index, state) -> restored.add(state));
        return List.copyOf(restored);
    }

    public Map<LocalDate, EmployeeStatistics> aggregateStatisticsBetween(LocalDate startDate,
                                                                         LocalDate endDate) {
        validateTargetDate(startDate);
        validateTargetDate(endDate);

        if (startDate.isAfter(endDate)) {
            throw new BusinessLogicException(ExceptionCode.INVALID_DATE_RANGE);
        }

        List<LocalDate> targetDates = startDate.datesUntil(endDate.plusDays(1)).toList();

        return aggregateStatisticsAtDates(targetDates);
    }

    public Map<LocalDate, EmployeeStatistics> aggregateStatisticsAtDates(
            List<LocalDate> targetDates) {
        if (targetDates == null) {
            throw new BusinessLogicException(ExceptionCode.INVALID_STATISTICS_DATE);
        }

        if (targetDates.isEmpty()) {
            return Map.of();
        }

        targetDates.forEach(this::validateTargetDate);

        List<LocalDate> sortedDates = targetDates.stream()
                .distinct()
                .sorted(Comparator.reverseOrder())
                .toList();

        long[] totals = new long[sortedDates.size()];
        long[] active = new long[sortedDates.size()];
        long[] resigned = new long[sortedDates.size()];
        replay(sortedDates, ReplayMode.HEADCOUNT, (i, state) -> {
            if (state.hireDate().isAfter(sortedDates.get(i))) {
                return;
            }
            totals[i]++;
            switch (state.status()) {
                case ACTIVE -> active[i]++;
                case RESIGNED -> resigned[i]++;
                case ON_LEAVE -> {
                }
            }
        });

        Map<LocalDate, EmployeeStatistics> results = new HashMap<>();
        for (int i = 0; i < sortedDates.size(); i++) {
            results.put(sortedDates.get(i),
                    new EmployeeStatistics(totals[i], active[i], resigned[i]));
        }
        return results;
    }

    private void replay(List<LocalDate> dates, ReplayMode mode,
                        BiConsumer<Integer, EmployeeHistoricalState> accept) {
        Instant[] cutoffs = dates.stream().map(this::getCutoff).toArray(Instant[]::new);
        Pageable page = PageRequest.of(0, BATCH_SIZE);
        String cursor = null;

        try (Stream<EmployeeHistoryProjection> histories = employeeChangeHistoryRepository.findHistoriesForRestoration(
                cutoffs[cutoffs.length - 1])) {
            Iterator<EmployeeHistoryProjection> iterator = histories.iterator();
            EmployeeHistoryProjection next = iterator.hasNext() ? iterator.next() : null;
            while (true) {
                var batch = employeeRepository.findStatisticsBatch(cursor, page);
                for (EmployeeStatisticsProjection employee : batch) {
                    while (next != null && next.type() == ChangeType.DELETED) {
                        next = replayEmployee(next.employeeNumber(), null, next, iterator, cutoffs,
                                mode, accept);
                    }
                    next = replayEmployee(employee.employeeNumber(), employee, next, iterator,
                            cutoffs, mode, accept);
                }
                if (batch.size() < BATCH_SIZE) {
                    break;
                }
                cursor = batch.get(batch.size() - 1).employeeNumber();
            }
            while (next != null) {
                next = replayEmployee(next.employeeNumber(), null, next, iterator, cutoffs, mode,
                        accept);
            }
        }
    }

    private EmployeeHistoryProjection replayEmployee(String number,
                                                     EmployeeStatisticsProjection employee,
                                                     EmployeeHistoryProjection next,
                                                     Iterator<EmployeeHistoryProjection> iterator,
                                                     Instant[] cutoffs, ReplayMode mode,
                                                     BiConsumer<Integer, EmployeeHistoricalState> accept) {
        // Deleted records are only needed when reconstructing an audit snapshot.
        if (employee == null && mode == ReplayMode.HEADCOUNT) {
            while (next != null && number.equals(next.employeeNumber())) {
                next = iterator.hasNext() ? iterator.next() : null;
            }
            return next;
        }

        EmployeeHistoricalState state = null;
        if (employee != null) {
            if (employee.createdAt() == null || employee.hireDate() == null ||
                    employee.status() == null) {
                throw new BusinessLogicException(ExceptionCode.HISTORICAL_DATA_INCOMPLETE);
            }
            state = new EmployeeHistoricalState(number, employee.hireDate(), employee.status());
        }

        for (int i = 0; i < cutoffs.length; i++) {
            while (next != null && number.equals(next.employeeNumber()) &&
                    !next.createdAt().isBefore(cutoffs[i])) {
                state = switch (next.type()) {
                    case CREATED -> mode == ReplayMode.AUDIT ? null : state;
                    case DELETED -> restoreBeforeState(next, null, mode);
                    case UPDATED -> {
                        if (state == null) {
                            throw new BusinessLogicException(
                                    ExceptionCode.HISTORICAL_DATA_INCOMPLETE);
                        }
                        yield restoreBeforeState(next, state, mode);
                    }
                };
                next = iterator.hasNext() ? iterator.next() : null;
            }
            if (state != null && (mode == ReplayMode.HEADCOUNT || employee == null ||
                    employee.createdAt().isBefore(cutoffs[i]))) {
                accept.accept(i, state);
            }
        }
        return next;
    }

    private EmployeeHistoricalState restoreBeforeState(EmployeeHistoryProjection history,
                                                       EmployeeHistoricalState currentState,
                                                       ReplayMode mode) {
        LocalDate hireDate = currentState != null ? currentState.hireDate() : null;

        EmployeeStatus status = currentState != null ? currentState.status() : null;

        try {
            if (history.hireDateDiffId() != null &&
                    (currentState == null || mode == ReplayMode.AUDIT)) {
                hireDate = history.beforeHireDate() == null ?
                        null :
                        LocalDate.parse(history.beforeHireDate());
            }
            if (history.statusDiffId() != null) {
                status = history.beforeStatus() == null ?
                        null :
                        EmployeeStatus.valueOf(history.beforeStatus());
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

    // 감사용 복원은 당시 입력값을, 인원 통계는 최종 정정된 입사일을 사용한다.
    private enum ReplayMode {AUDIT, HEADCOUNT}
}
