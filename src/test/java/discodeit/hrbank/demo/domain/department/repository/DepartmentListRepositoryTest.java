package discodeit.hrbank.demo.domain.department.repository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import discodeit.hrbank.demo.domain.department.entity.Department;
import jakarta.persistence.EntityManager;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:departmentlisttest;MODE=PostgreSQL",
        "spring.sql.init.mode=never",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@Transactional
class DepartmentListRepositoryTest {

    @Autowired
    private DepartmentRepository departmentRepository;

    @Autowired
    private EntityManager entityManager;

    private Department development;
    private Department humanResources;
    private Department finance;
    private Department technology;

    @BeforeEach
    void setUp() {
        development = departmentRepository.save(
                new Department(
                        "개발팀",
                        "소프트웨어 개발",
                        LocalDate.of(2020, 1, 1)
                )
        );

        humanResources = departmentRepository.save(
                new Department(
                        "인사팀",
                        "직원 관리",
                        LocalDate.of(2020, 1, 1)
                )
        );

        finance = departmentRepository.save(
                new Department(
                        "재무팀",
                        "재무 관리",
                        LocalDate.of(2021, 1, 1)
                )
        );

        technology = departmentRepository.save(
                new Department(
                        "기술팀",
                        "기술 개발",
                        LocalDate.of(2022, 1, 1)
                )
        );

        entityManager.flush();
        entityManager.clear();
    }

    @Test
    void findAllDepartments() {
        List<Department> result =
                departmentRepository.findByEstablishedDateAsc(
                        null, null, null, PageRequest.of(0, 10)
                );

        assertThat(result).hasSize(4);
    }

    @Test
    void searchByName() {
        List<Department> result =
                departmentRepository.findByNameAsc(
                        "인사", null, null, PageRequest.of(0, 10)
                );

        assertThat(result)
                .extracting(Department::getName)
                .containsExactly("인사팀");
    }

    @Test
    void searchByDescription() {
        List<Department> result =
                departmentRepository.findByNameAsc(
                        "소프트웨어", null, null, PageRequest.of(0, 10)
                );

        assertThat(result)
                .extracting(Department::getName)
                .containsExactly("개발팀");
    }

    @Test
    void searchByNameOrDescription() {
        List<Department> result =
                departmentRepository.findByNameAsc(
                        "개발", null, null, PageRequest.of(0, 10)
                );

        assertThat(result)
                .extracting(Department::getName)
                .containsExactlyInAnyOrder("개발팀", "기술팀");
    }

    @Test
    void countSearchResults() {
        long count =
                departmentRepository.countByKeyword("개발");

        assertThat(count).isEqualTo(2L);
    }

    @Test
    void sortByNameAsc() {
        List<Department> result =
                departmentRepository.findByNameAsc(
                        null, null, null, PageRequest.of(0, 10)
                );

        assertThat(result)
                .extracting(Department::getName)
                .containsExactly(
                        "개발팀", "기술팀", "인사팀", "재무팀"
                );
    }

    @Test
    void sortByNameDesc() {
        List<Department> result =
                departmentRepository.findByNameDesc(
                        null, null, null, PageRequest.of(0, 10)
                );

        assertThat(result)
                .extracting(Department::getName)
                .containsExactly(
                        "재무팀", "인사팀", "기술팀", "개발팀"
                );
    }

    @Test
    void sortByEstablishedDateAsc() {
        List<Department> result =
                departmentRepository.findByEstablishedDateAsc(
                        null, null, null, PageRequest.of(0, 10)
                );

        assertThat(result)
                .extracting(Department::getId)
                .containsExactly(
                        development.getId(),
                        humanResources.getId(),
                        finance.getId(),
                        technology.getId()
                );
    }

    @Test
    void sortByEstablishedDateDesc() {
        List<Department> result =
                departmentRepository.findByEstablishedDateDesc(
                        null, null, null, PageRequest.of(0, 10)
                );

        assertThat(result)
                .extracting(Department::getId)
                .containsExactly(
                        technology.getId(),
                        finance.getId(),
                        humanResources.getId(),
                        development.getId()
                );
    }

    @Test
    void paginateSameEstablishedDate() {
        List<Department> result =
                departmentRepository.findByEstablishedDateAsc(
                        null,
                        development.getEstablishedDate(),
                        development.getId(),
                        PageRequest.of(0, 1)
                );

        assertThat(result)
                .extracting(Department::getId)
                .containsExactly(humanResources.getId());
    }

    @Test
    void paginateWithoutDuplicatesOrMissingData() {
        List<Long> ids = new ArrayList<>();

        LocalDate cursor = null;
        Long idAfter = null;

        for (int page = 0; page < 5; page++) {
            List<Department> result =
                    departmentRepository.findByEstablishedDateAsc(
                            null,
                            cursor,
                            idAfter,
                            PageRequest.of(0, 2)
                    );

            if (result.isEmpty()) {
                break;
            }

            ids.addAll(
                    result.stream()
                            .map(Department::getId)
                            .toList()
            );

            Department last = result.get(result.size() - 1);

            cursor = last.getEstablishedDate();
            idAfter = last.getId();
        }

        assertThat(ids)
                .doesNotHaveDuplicates()
                .containsExactly(
                        development.getId(),
                        humanResources.getId(),
                        finance.getId(),
                        technology.getId()
                );
    }

    @Test
    void countEmployeesByDepartmentIds() {
        entityManager.createNativeQuery("""
                        INSERT INTO employees (
                            employee_number,
                            name,
                            email,
                            department_id,
                            position,
                            hire_date,
                            status,
                            created_at,
                            updated_at
                        )
                        VALUES (
                            :employeeNumber,
                            :name,
                            :email,
                            :departmentId,
                            '사원',
                            CURRENT_DATE,
                            'ACTIVE',
                            CURRENT_TIMESTAMP,
                            CURRENT_TIMESTAMP
                        )
                        """)
                .setParameter("employeeNumber", "TEST-001")
                .setParameter("name", "테스트 직원")
                .setParameter("email", "test@example.com")
                .setParameter("departmentId", development.getId())
                .executeUpdate();

        List<Object[]> result =
                departmentRepository.countEmployeesByDepartmentIds(
                        List.of(
                                development.getId(),
                                humanResources.getId()
                        )
                );

        assertThat(result).hasSize(1);

        assertThat(result.get(0)[0])
                .isEqualTo(development.getId());

        assertThat(result.get(0)[1])
                .isEqualTo(1L);
    }
}