package discodeit.hrbank.demo.domain.history.service;

import discodeit.hrbank.demo.domain.employee.entity.Employee;
import discodeit.hrbank.demo.domain.global.dto.CursorPageResponseDto;
import discodeit.hrbank.demo.domain.history.dto.ChangeLogResponseDto;
import discodeit.hrbank.demo.domain.history.dto.ChangeLogSearchRequestDto;
import discodeit.hrbank.demo.domain.history.entity.ChangeType;
import discodeit.hrbank.demo.domain.history.entity.DiffLog;
import discodeit.hrbank.demo.domain.history.entity.EmployeeChangeHistory;
import discodeit.hrbank.demo.domain.history.mapper.HistoryMapper;
import discodeit.hrbank.demo.domain.history.repository.EmployeeChangeHistoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class HistoryService {
    private final EmployeeChangeHistoryRepository historyRepository;
    private final HistoryMapper historyMapper;

    @Transactional
    public void recordCreated(Employee createdEmployee,String memo, String ipAddress){
        EmployeeSnapshot after = historyMapper.toSnapshot(createdEmployee);

        EmployeeChangeHistory history = EmployeeChangeHistory.builder()
                .type(ChangeType.CREATED)
                .employeeNumber(after.employeeNumber())
                .employeeName(after.name())
                .profileImageId(after.profileImageId())
                .memo(memo)
                .ipAddress(ipAddress)
                .build();

        List<DiffLog> diffs = extractDiffs(null, after);
        diffs.forEach(history::addDiffLog);

        historyRepository.save(history);
    }
    @Transactional
    public void recordUpdated(EmployeeSnapshot before, Employee updatedEmployee, String memo, String ipAddress){
        EmployeeSnapshot after = historyMapper.toSnapshot(updatedEmployee);
        List<DiffLog> diffs =extractDiffs(before,after);
        if (diffs.isEmpty() && (memo == null || memo.isBlank())){
            return;
        }
        EmployeeChangeHistory history = EmployeeChangeHistory.builder()
                .type(ChangeType.UPDATED)
                .employeeNumber(after.employeeNumber())
                .employeeName(after.name())
                .profileImageId(after.profileImageId())
                .memo(memo)
                .ipAddress(ipAddress)
                .build();
        diffs.forEach(history::addDiffLog);
        historyRepository.save(history);
    }
    @Transactional
    public void recordDeleted(Employee deletedEmployee, String memo, String ipAddress){
        EmployeeSnapshot before= historyMapper.toSnapshot(deletedEmployee);

        EmployeeChangeHistory history = EmployeeChangeHistory.builder()
                .type(ChangeType.DELETED)
                .employeeNumber(before.employeeNumber())
                .employeeName(before.name())
                .profileImageId(before.profileImageId())
                .memo(memo)
                .ipAddress(ipAddress)
                .build();

        List<DiffLog> diffs = extractDiffs(before,null);
        diffs.forEach(history::addDiffLog);

        historyRepository.save(history);
    }

    @Transactional(readOnly = true)
    public CursorPageResponseDto<ChangeLogResponseDto> findAllChangeLogs(ChangeLogSearchRequestDto request) {
        List<EmployeeChangeHistory> histories = historyRepository.findBySearchCondition(request);

        boolean hasNext = histories.size() > request.size();
        List<EmployeeChangeHistory> pageContent = histories.subList(
                0,
                Math.min(histories.size(), request.size())
        );

        List<ChangeLogResponseDto> content = pageContent.stream()
                .map(historyMapper::toResponseDto)
                .toList();

        EmployeeChangeHistory lastHistory = hasNext
                ? pageContent.get(pageContent.size() - 1)
                : null;

        String nextCursor = lastHistory == null
                ? null
                : createNextCursor(lastHistory, request.sortField());

        Long nextIdAfter = lastHistory == null
                ? null
                : lastHistory.getId();

        long totalElements = historyRepository.countBySearchCondition(request);

        return new CursorPageResponseDto<>(
                content,
                nextCursor,
                nextIdAfter,
                request.size(),
                totalElements,
                hasNext
        );
    }

    @Transactional(readOnly = true)
    public long countChangeLogs(Instant fromDate, Instant toDate) {
        Instant resolvedToDate = (toDate != null) ? toDate : Instant.now();
        Instant resolvedFromDate = (fromDate != null)
                ? fromDate
                : resolvedToDate.minus(7, ChronoUnit.DAYS);

        if (resolvedFromDate.isAfter(resolvedToDate)) {
            throw new IllegalArgumentException("시작 일시는 종료 일시보다 늦을 수 없습니다.");
        }

        return historyRepository.countByCreatedAtBetween(resolvedFromDate, resolvedToDate);
    }

    private String createNextCursor(
            EmployeeChangeHistory history,
            ChangeLogSearchRequestDto.SortField sortField
    ) {
        return switch (sortField) {
            case AT -> history.getCreatedAt().toString();
            case IP_ADDRESS -> history.getIpAddress();
        };
    }



    private void addDiffIfChanged(List<DiffLog> diffs, String propertyName, String beforeVal, String afterVal) {
        if (!Objects.equals(beforeVal, afterVal)) {
            diffs.add(DiffLog.builder()
                    .propertyName(propertyName)
                    .beforeValue(beforeVal)
                    .afterValue(afterVal)
                    .build());
        }
    }
    private List<DiffLog> extractDiffs(EmployeeSnapshot before, EmployeeSnapshot after) {
        List<DiffLog> diffs = new ArrayList<>();

        addDiffIfChanged(diffs, "name",
                before != null ? before.name() : null,
                after != null ? after.name() : null);

        addDiffIfChanged(diffs, "email",
                before != null ? before.email() : null,
                after != null ? after.email() : null);

        addDiffIfChanged(diffs, "department",
                before != null ? before.departmentName() : null,
                after != null ? after.departmentName() : null);

        addDiffIfChanged(diffs, "position",
                before != null ? before.position() : null,
                after != null ? after.position() : null);

        addDiffIfChanged(diffs, "hireDate",
                before != null && before.hireDate() != null ? before.hireDate().toString() : null,
                after != null && after.hireDate() != null ? after.hireDate().toString() : null);

        addDiffIfChanged(diffs, "status",
                before != null ? before.status() : null,
                after != null ? after.status() : null);

        addDiffIfChanged(diffs, "profileImageId",
                before != null && before.profileImageId() != null ? before.profileImageId().toString() : null,
                after != null && after.profileImageId() != null ? after.profileImageId().toString() : null);

        return diffs;
    }
}
