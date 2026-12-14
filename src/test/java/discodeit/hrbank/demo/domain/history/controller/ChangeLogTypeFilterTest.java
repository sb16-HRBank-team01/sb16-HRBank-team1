package discodeit.hrbank.demo.domain.history.controller;

import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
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
class ChangeLogTypeFilterTest {

    private static final String PATH = "/api/change-logs";
    private static final String AT = "2025-01-01T00:00:00Z";
    private MockMvc mvc;

    @BeforeEach
    void setUp(@Autowired WebApplicationContext context, @Autowired JdbcTemplate jdbc) {
        mvc = MockMvcBuilders.webAppContextSetup(context).build();
        Instant timestamp = Instant.parse(AT);
        jdbc.update("""
                INSERT INTO employee_change_histories
                    (id, type, employee_number, employee_name, ip_address, created_at)
                VALUES (101, 'CREATED', 'E001', 'Kim', '127.0.0.1', ?),
                       (102, 'UPDATED', 'E001', 'Kim', '127.0.0.1', ?),
                       (103, 'DELETED', 'E002', 'Lee', '127.0.0.1', ?)
                """, timestamp, timestamp, timestamp);
    }

    @Test
    void acceptsFrontendRequestWithEmptyFilters() throws Exception {
        mvc.perform(get(PATH + "?employeeNumber=&type=ALL&memo=&ipAddress=&atFrom=&atTo=" +
                        "&sortField=at&sortDirection=desc&size=20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.content[0].type").value("DELETED"))
                .andExpect(jsonPath("$.content[1].type").value("UPDATED"))
                .andExpect(jsonPath("$.content[2].type").value("CREATED"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   ", " all ", "All"})
    void treatsAllAndBlankLikeOmittedType(String type) throws Exception {
        String unfiltered = mvc.perform(get(PATH))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        mvc.perform(get(PATH).param("type", type))
                .andExpect(status().isOk())
                .andExpect(content().string(unfiltered));
    }

    @ParameterizedTest
    @ValueSource(strings = {"CREATED", "UPDATED", "DELETED"})
    void selectsOnlyRequestedType(String type) throws Exception {
        mvc.perform(get(PATH).param("type", type))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].type").value(type));
    }

    @Test
    void preservesEmployeeFilterAndCursorForTiedTimestamps() throws Exception {
        mvc.perform(
                        get(PATH).param("type", "ALL").param("employeeNumber", "001").param("size", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.content[0].id").value(102))
                .andExpect(jsonPath("$.nextCursor").value(AT))
                .andExpect(jsonPath("$.nextIdAfter").value(102))
                .andExpect(jsonPath("$.hasNext").value(true));

        mvc.perform(get(PATH).param("type", "ALL")
                        .param("employeeNumber", "001")
                        .param("size", "1")
                        .param("cursor", AT)
                        .param("idAfter", "102"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.content[0].id").value(101))
                .andExpect(jsonPath("$.hasNext").value(false));
    }

    @Test
    void rejectsUnknownType() throws Exception {
        mvc.perform(get(PATH).param("type", "UNKNOWN"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }
}
