package discodeit.hrbank.demo.domain.dashboard.controller;

import discodeit.hrbank.demo.domain.department.entity.Department;
import discodeit.hrbank.demo.domain.employee.entity.Employee;
import discodeit.hrbank.demo.domain.employee.entity.EmployeeStatus;
import discodeit.hrbank.demo.global.exception.ExceptionCode;
import jakarta.persistence.EntityManager;
import java.time.LocalDate;
import java.time.ZoneId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:employee-trend-test;MODE=PostgreSQL",
        "spring.sql.init.mode=never", "spring.jpa.hibernate.ddl-auto=create-drop"})
@Transactional
class DashboardCountDistributionControllerTest {

    private static final String COUNT = "/api/employees/count";
    private static final String DISTRIBUTION = "/api/employees/stats/distribution";

    @Autowired
    private EntityManager em;
    private MockMvc mvc;

    @BeforeEach
    void setUp(@Autowired WebApplicationContext context) {
        mvc = MockMvcBuilders.webAppContextSetup(context).build();
    }

    @Test
    void countsAllStatusesAndSupportsActiveOnlyForThisMonth() throws Exception {
        LocalDate today = LocalDate.now(ZoneId.of("Asia/Seoul"));
        LocalDate first = today.withDayOfMonth(1);
        Department team = department("개발팀");
        add(team, "previous", first.minusDays(1), EmployeeStatus.ACTIVE);
        add(team, "new", first, EmployeeStatus.ACTIVE);
        add(team, "leave", today, EmployeeStatus.ON_LEAVE);
        add(team, "former", today, EmployeeStatus.RESIGNED);
        add(team, "future", today.plusDays(1), EmployeeStatus.ACTIVE);

        mvc.perform(get(COUNT)).andExpect(status().isOk()).andExpect(content().string("4"));
        mvc.perform(
                        get(COUNT).param("fromDate", first.toString()).param("toDate", today.toString()))
                .andExpect(status().isOk())
                .andExpect(content().string("3"));
        mvc.perform(get(COUNT).param("fromDate", first.toString()).param("status", "ACTIVE"))
                .andExpect(status().isOk())
                .andExpect(content().string("1"));
    }

    @Test
    void defaultsToActiveDepartmentsAndAcceptsPositionAndStatus() throws Exception {
        Department a = department("개발팀");
        Department b = department("인사팀");
        LocalDate date = LocalDate.of(2024, 1, 1);
        add(a, "one", date, EmployeeStatus.ACTIVE);
        add(a, "two", date, EmployeeStatus.ACTIVE);
        add(b, "three", date, EmployeeStatus.ACTIVE);
        add(b, "four", date, EmployeeStatus.ON_LEAVE);

        mvc.perform(get(DISTRIBUTION))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].groupKey").value("개발팀"))
                .andExpect(jsonPath("$[0].count").value(2))
                .andExpect(jsonPath("$[0].percentage").value(66.7))
                .andExpect(jsonPath("$[1].groupKey").value("인사팀"))
                .andExpect(jsonPath("$[1].count").value(1))
                .andExpect(jsonPath("$[1].percentage").value(33.3));

        mvc.perform(get(DISTRIBUTION).param("groupBy", "position").param("status", "ON_LEAVE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].groupKey").value("팀원"))
                .andExpect(jsonPath("$[0].count").value(1))
                .andExpect(jsonPath("$[0].percentage").value(100.0));
    }

    @Test
    void returnsZeroAndEmptyArrayWithoutEmployees() throws Exception {
        mvc.perform(get(COUNT)).andExpect(status().isOk()).andExpect(content().string("0"));
        mvc.perform(get(DISTRIBUTION)).andExpect(status().isOk()).andExpect(content().string("[]"));
    }

    @ParameterizedTest
    @CsvSource({"/api/employees/count?fromDate=2025-02-01&toDate=2025-01-31, INVALID_DATE_RANGE",
            "/api/employees/count?fromDate=invalid, INVALID_PARAMETER_TYPE",
            "/api/employees/count?status=UNKNOWN, INVALID_PARAMETER_TYPE",
            "/api/employees/stats/distribution?groupBy=name, INVALID_GROUP_BY",
            "/api/employees/stats/distribution?status=UNKNOWN, INVALID_PARAMETER_TYPE"})
    void reportsBadRequest(String url, ExceptionCode error) throws Exception {
        mvc.perform(get(url))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value(error.getMessage()));
    }

    private Department department(String name) {
        Department department = new Department(name, "테스트", LocalDate.of(2020, 1, 1));
        em.persist(department);
        return department;
    }

    private void add(Department department, String name, LocalDate date, EmployeeStatus status) {
        Employee employee = new Employee(name, name + "@example.test", department, "팀원", date,
                null);
        employee.update(null, null, null, null, null, status);
        em.persist(employee);
    }
}
