package discodeit.hrbank.demo.domain.department.repository;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;

import discodeit.hrbank.demo.domain.department.entity.Department;
import jakarta.persistence.EntityManager;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:departmentupdatetest;MODE=PostgreSQL",
        "spring.sql.init.mode=never",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@Transactional
class DepartmentUpdateRepositoryTest {

    @Autowired
    private DepartmentRepository departmentRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void updateDepartment() {
        Department department = departmentRepository.saveAndFlush(
                new Department(
                        "개발팀",
                        "기존 설명",
                        LocalDate.of(2020, 1, 1)
                )
        );

        Long id = department.getId();

        department.updateName("기술팀");
        department.updateDescription("수정된 설명");
        department.updateEstablishedDate(
                LocalDate.of(2025, 1, 1)
        );

        entityManager.flush();
        entityManager.clear();

        Department updatedDepartment =
                departmentRepository.findById(id).orElseThrow();

        assertThat(updatedDepartment.getName())
                .isEqualTo("기술팀");

        assertThat(updatedDepartment.getDescription())
                .isEqualTo("수정된 설명");

        assertThat(updatedDepartment.getEstablishedDate())
                .isEqualTo(LocalDate.of(2025, 1, 1));
    }

    @Test
    void updateModifiedDate() throws InterruptedException {
        Department department = departmentRepository.saveAndFlush(
                new Department(
                        "개발팀",
                        "기존 설명",
                        LocalDate.of(2020, 1, 1)
                )
        );

        Long id = department.getId();

        entityManager.clear();

        department = departmentRepository.findById(id)
                .orElseThrow();

        Instant createdAt = department.getCreatedAt();
        Instant updatedAt = department.getUpdatedAt();

        assertThat(createdAt).isNotNull();
        assertThat(updatedAt).isNotNull();

        Thread.sleep(20);

        department.updateDescription("수정된 설명");

        entityManager.flush();
        entityManager.clear();

        Department updatedDepartment =
                departmentRepository.findById(id).orElseThrow();

        assertThat(updatedDepartment.getCreatedAt())
                .isEqualTo(createdAt);

        assertThat(updatedDepartment.getUpdatedAt())
                .isAfter(updatedAt);
    }

    @Test
    void existsDuplicateName() {
        Department department = departmentRepository.saveAndFlush(
                new Department(
                        "개발팀",
                        "개발 부서",
                        LocalDate.of(2020, 1, 1)
                )
        );

        departmentRepository.saveAndFlush(
                new Department(
                        "인사팀",
                        "인사 부서",
                        LocalDate.of(2021, 1, 1)
                )
        );

        boolean exists =
                departmentRepository.existsByNameAndIdNot(
                        "인사팀",
                        department.getId()
                );

        assertThat(exists).isTrue();
    }

    @Test
    void doesNotDuplicateOwnName() {
        Department department = departmentRepository.saveAndFlush(
                new Department(
                        "개발팀",
                        "개발 부서",
                        LocalDate.of(2020, 1, 1)
                )
        );

        boolean exists =
                departmentRepository.existsByNameAndIdNot(
                        "개발팀",
                        department.getId()
                );

        assertThat(exists).isFalse();
    }
}