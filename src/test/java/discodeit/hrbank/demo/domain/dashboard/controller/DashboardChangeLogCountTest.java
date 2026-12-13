package discodeit.hrbank.demo.domain.dashboard.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:employee-trend-test;MODE=PostgreSQL",
        "spring.sql.init.mode=never",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@Transactional
class DashboardChangeLogCountTest {

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void countsAllChangeTypesDuringSevenDaysEndingAtRequestedTime(
            @Autowired WebApplicationContext context
    ) throws Exception {
        var mvc = MockMvcBuilders.webAppContextSetup(context).build();
        Instant now = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        insertChange("CREATED", now.minus(10, ChronoUnit.DAYS));
        insertChange("UPDATED", now.minus(2, ChronoUnit.DAYS));
        insertChange("DELETED", now.minus(1, ChronoUnit.DAYS));

        mvc.perform(get("/api/change-logs/count"))
                .andExpect(status().isOk())
                .andExpect(content().string("2"));

        // 종료일만 지정하면 해당 시각부터 7일 전까지 집계한다.
        mvc.perform(get("/api/change-logs/count")
                        .param("toDate", now.minus(3, ChronoUnit.DAYS).toString()))
                .andExpect(status().isOk())
                .andExpect(content().string("1"));

        mvc.perform(get("/api/change-logs/count")
                        .param("fromDate", now.minus(11, ChronoUnit.DAYS).toString())
                        .param("toDate", now.toString()))
                .andExpect(status().isOk())
                .andExpect(content().string("3"));
    }

    private void insertChange(String type, Instant createdAt) {
        jdbc.update("""
                INSERT INTO employee_change_histories
                    (type, employee_number, employee_name, ip_address, created_at)
                VALUES (?, 'E101', 'Kim', '127.0.0.1', ?)
                """, type, createdAt);
    }
}
