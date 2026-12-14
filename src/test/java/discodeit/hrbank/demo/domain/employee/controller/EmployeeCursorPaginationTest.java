package discodeit.hrbank.demo.domain.employee.controller;

import discodeit.hrbank.demo.domain.department.entity.Department;
import discodeit.hrbank.demo.domain.employee.entity.Employee;
import jakarta.persistence.EntityManager;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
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
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {"spring.datasource.url=jdbc:h2:mem:employee-cursor;MODE=PostgreSQL",
        "spring.sql.init.mode=never", "spring.jpa.hibernate.ddl-auto=create-drop"})
@Transactional
class EmployeeCursorPaginationTest {
    private static final String URL = "/api/employees";
    private final JsonMapper mapper = JsonMapper.builder().build();
    @Autowired
    private EntityManager em;
    @Autowired
    private WebApplicationContext context;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).build();
        LocalDate date = LocalDate.of(2026, 2, 2);
        Department department = new Department("개발", "개발팀", date.minusYears(1));
        em.persist(department);
        for (int i = 0; i < 11; i++) {
            em.persist(new Employee(i < 6 ? "김_가온" : "이정민", "test" + i + "@example.com", department,
                    "사원", date.plusDays(i < 6 ? 0 : 1), null));
        }
        em.flush();
        em.clear();
    }

    @ParameterizedTest
    @CsvSource({"hireDate,desc", "hireDate,asc", "name,asc", "name,desc", "employeeNumber,asc",
            "employeeNumber,desc"})
    void cursorAloneReturnsEveryEmployeeInOrder(String field, String direction) throws Exception {
        JsonNode all = page(field, direction, 20, null, null);
        List<Long> expected = new ArrayList<>();
        all.get("content").forEach(row -> expected.add(row.get("id").asLong()));
        assertThat(expected).hasSize(11).doesNotHaveDuplicates();

        List<Long> actual = new ArrayList<>();
        String cursor = null;
        for (int i = 0; i < 4; i++) {
            JsonNode page = page(field, direction, 3, cursor, null);
            assertThat(page.get("totalElements").asInt()).isEqualTo(11);
            page.get("content").forEach(row -> actual.add(row.get("id").asLong()));
            assertThat(page.get("hasNext").asBoolean()).isEqualTo(i < 3);
            if (i < 3) {
                cursor = page.get("nextCursor").asString();
                assertThat(page.get("nextIdAfter").asLong()).isEqualTo(
                        actual.get(actual.size() - 1));
            } else {
                assertThat(page.path("nextCursor").isNull() || !page.has("nextCursor")).isTrue();
            }
        }
        assertThat(actual).containsExactlyElementsOf(expected);
    }

    @Test
    void supportsBothLegacyAndEncodedRequestsAtTenEmployeeBoundary() throws Exception {
        JsonNode first = page("hireDate", "desc", 10, null, null);
        String cursor = first.get("nextCursor").asString();
        long id = first.get("nextIdAfter").asLong();
        JsonNode last = page("hireDate", "desc", 10, cursor, null);
        assertThat(last.get("content").size()).isEqualTo(1);
        assertThat(page("hireDate", "desc", 10, cursor, id)).isEqualTo(last);
        assertThat(page("hireDate", "desc", 10, "2026-02-02", id)).isEqualTo(last);
        mvc.perform(get(URL).param("sortField", "hireDate")
                .param("sortDirection", "desc")
                .param("cursor", cursor)
                .param("idAfter", String.valueOf(id + 1))).andExpect(status().isBadRequest());
        mvc.perform(get(URL).param("sortField", "name").param("cursor", cursor))
                .andExpect(status().isBadRequest());
    }

    @Test
    void rejectsInvalidOrIncompleteCursors() throws Exception {
        for (String cursor : List.of("v1.!", "v1.e30", "2026-02-02")) {
            mvc.perform(get(URL).param("cursor", cursor)).andExpect(status().isBadRequest());
        }
        mvc.perform(get(URL).param("idAfter", "5")).andExpect(status().isBadRequest());
    }

    private JsonNode page(String field, String direction, int size, String cursor, Long id)
            throws Exception {
        var request = get(URL).param("sortField", field)
                .param("sortDirection", direction)
                .param("size", String.valueOf(size));
        if (cursor != null)
            request.param("cursor", cursor);
        if (id != null)
            request.param("idAfter", id.toString());
        return mapper.readTree(mvc.perform(request)
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsByteArray());
    }
}
