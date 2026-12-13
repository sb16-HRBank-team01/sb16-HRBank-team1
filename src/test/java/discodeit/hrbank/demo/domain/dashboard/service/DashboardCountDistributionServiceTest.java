package discodeit.hrbank.demo.domain.dashboard.service;

import discodeit.hrbank.demo.domain.dashboard.dto.EmployeeDistributionResponseDto;
import discodeit.hrbank.demo.domain.dashboard.mapper.DashboardMapper;
import discodeit.hrbank.demo.domain.employee.repository.EmployeeRepository;
import discodeit.hrbank.demo.domain.employee.repository.projection.EmployeeDistributionProjection;
import discodeit.hrbank.demo.global.exception.BusinessLogicException;
import discodeit.hrbank.demo.global.exception.ExceptionCode;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import static discodeit.hrbank.demo.domain.employee.entity.EmployeeStatus.ACTIVE;
import static discodeit.hrbank.demo.domain.employee.entity.EmployeeStatus.ON_LEAVE;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DashboardCountDistributionServiceTest {

    @Mock
    private EmployeeRepository employees;
    @Spy
    private DashboardMapper mapper = Mappers.getMapper(DashboardMapper.class);
    @InjectMocks
    private DashboardService service;

    @Test
    void defaultsEndDateToTodayInSeoul() {
        LocalDate today = LocalDate.now(ZoneId.of("Asia/Seoul"));
        LocalDate first = today.withDayOfMonth(1);
        when(employees.countEmployees(null, first, today)).thenReturn(5L);

        assertThat(service.countEmployees(null, first, null)).isEqualTo(5L);
    }

    @Test
    void rejectsReversedDatesBeforeQuerying() {
        LocalDate end = LocalDate.of(2025, 1, 31);
        assertThatThrownBy(
                () -> service.countEmployees(ACTIVE, end.plusDays(1), end)).isInstanceOfSatisfying(
                BusinessLogicException.class, ex -> assertThat(ex.getExceptionCode()).isEqualTo(
                        ExceptionCode.INVALID_DATE_RANGE));
        verifyNoInteractions(employees);
    }

    @Test
    void roundsDepartmentSharesToOneDecimalPlace() {
        when(employees.countByDepartment(ACTIVE)).thenReturn(
                List.of(new Group("개발", 2L), new Group("인사", 1L)));

        assertThat(service.getEmployeeDistribution("department", ACTIVE)).containsExactly(
                new EmployeeDistributionResponseDto("개발", 2L, 66.7),
                new EmployeeDistributionResponseDto("인사", 1L, 33.3));
    }

    @Test
    void usesOnlyRequestedStatusForPositionShare() {
        when(employees.countByPosition(ON_LEAVE)).thenReturn(List.of(new Group("팀장", 4L)));

        assertThat(service.getEmployeeDistribution("position", ON_LEAVE)).containsExactly(
                new EmployeeDistributionResponseDto("팀장", 4L, 100.0));
    }

    @Test
    void returnsEmptyListWhenThereAreNoGroups() {
        when(employees.countByPosition(ACTIVE)).thenReturn(List.of());
        assertThat(service.getEmployeeDistribution("position", ACTIVE)).isEmpty();
    }

    @Test
    void rejectsUnsupportedGroupingBeforeQuerying() {
        assertThatThrownBy(
                () -> service.getEmployeeDistribution("name", ACTIVE)).isInstanceOfSatisfying(
                BusinessLogicException.class,
                ex -> assertThat(ex.getExceptionCode()).isEqualTo(ExceptionCode.INVALID_GROUP_BY));
        verifyNoInteractions(employees);
    }

    private record Group(String groupKey, Long count) implements EmployeeDistributionProjection {
        @Override
        public String getGroupKey() {
            return groupKey;
        }

        @Override
        public Long getEmployeeCount() {
            return count;
        }
    }
}
