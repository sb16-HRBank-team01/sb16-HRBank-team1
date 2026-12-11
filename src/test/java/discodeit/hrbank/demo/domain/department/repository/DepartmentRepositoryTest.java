package discodeit.hrbank.demo.domain.department.repository;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

import discodeit.hrbank.demo.domain.department.entity.Department;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:departmenttest;MODE=PostgreSQL",
        "spring.sql.init.mode=never",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@Transactional
class DepartmentRepositoryTest {

    @Autowired
    private DepartmentRepository departmentRepository;

    @Test
    void saveDepartment() {
        Department department = new Department(
                "개발팀",
                "서비스 개발 담당",
                LocalDate.of(2026, 12, 9)
        );

        Department saved = departmentRepository.saveAndFlush(department);

        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getName()).isEqualTo("개발팀");
        assertThat(saved.getCreatedAt()).isNotNull();
        assertThat(saved.getUpdatedAt()).isNotNull();
    }

    @Test
    void findDepartment() {
        Department department = new Department(
                "인사팀",
                "인사 관리 담당",
                LocalDate.of(2026, 12, 9)
        );

        Department saved = departmentRepository.saveAndFlush(department);

        Department found = departmentRepository
                .findById(saved.getId())
                .orElseThrow();

        assertThat(found.getName()).isEqualTo("인사팀");
    }
}