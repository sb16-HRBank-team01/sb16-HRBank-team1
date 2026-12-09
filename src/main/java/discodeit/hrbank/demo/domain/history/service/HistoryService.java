package discodeit.hrbank.demo.domain.history.service;

import discodeit.hrbank.demo.domain.employee.entity.Employee;
import discodeit.hrbank.demo.domain.history.entity.ChangeType;
import discodeit.hrbank.demo.domain.history.entity.DiffLog;
import discodeit.hrbank.demo.domain.history.entity.EmployeeChangeHistory;
import discodeit.hrbank.demo.domain.history.mapper.HistoryMapper;
import discodeit.hrbank.demo.domain.history.repository.EmployeeChangeHistoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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
    public void recordUpdated(EmployeeSnapshot berfore, Employee updatedEmployee, String memo, String ipAddress){
        EmployeeSnapshot after = historyMapper.toSnapshot(updatedEmployee);
        List<DiffLog> diffs =extractDiffs(berfore,after);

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
        Optional<EmployeeSnapshot> beforeSnapshot = Optional.ofNullable(before);
        Optional<EmployeeSnapshot> afterSnapshot = Optional.ofNullable(after);

        addDiffIfChanged(diffs, "이름",
                beforeSnapshot.map(EmployeeSnapshot::name).orElse(null),
                afterSnapshot.map(EmployeeSnapshot::name).orElse(null));

        addDiffIfChanged(diffs, "이메일",
                beforeSnapshot.map(EmployeeSnapshot::email).orElse(null),
                afterSnapshot.map(EmployeeSnapshot::email).orElse(null));

        addDiffIfChanged(diffs, "부서",
                beforeSnapshot.map(EmployeeSnapshot::departmentName).orElse(null),
                afterSnapshot.map(EmployeeSnapshot::departmentName).orElse(null));

        addDiffIfChanged(diffs, "직함",
                beforeSnapshot.map(EmployeeSnapshot::position).orElse(null),
                afterSnapshot.map(EmployeeSnapshot::position).orElse(null));

        addDiffIfChanged(diffs, "입사일",
                beforeSnapshot.map(EmployeeSnapshot::hireDate).map(Object::toString).orElse(null),
                afterSnapshot.map(EmployeeSnapshot::hireDate).map(Object::toString).orElse(null));

        addDiffIfChanged(diffs, "상태",
                beforeSnapshot.map(EmployeeSnapshot::status).orElse(null),
                afterSnapshot.map(EmployeeSnapshot::status).orElse(null));

        addDiffIfChanged(diffs, "프로필 이미지",
                beforeSnapshot.map(EmployeeSnapshot::profileImageId).map(Object::toString).orElse(null),
                afterSnapshot.map(EmployeeSnapshot::profileImageId).map(Object::toString).orElse(null));

        return diffs;
    }
}
