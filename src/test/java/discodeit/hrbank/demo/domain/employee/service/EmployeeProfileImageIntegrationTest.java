package discodeit.hrbank.demo.domain.employee.service;

import discodeit.hrbank.demo.domain.department.repository.DepartmentRepository;
import discodeit.hrbank.demo.domain.employee.repository.EmployeeRepository;
import discodeit.hrbank.demo.domain.file.repository.BinaryContentRepository;
import discodeit.hrbank.demo.domain.file.service.FileService;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.PlatformTransactionManager;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:employee-profile-image-test;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.sql.init.mode=never"
})
@ActiveProfiles("local")
public class EmployeeProfileImageIntegrationTest {

    private static final Path STORAGE_PATH =
            createTempDirectory();

    @Autowired
    private EmployeeService employeeService;

    @Autowired
    private EmployeeRepository employeeRepository;

    @Autowired
    private DepartmentRepository departmentRepository;

    @Autowired
    private BinaryContentRepository binaryContentRepository;

    @Autowired
    private FileService fileService;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @DynamicPropertySource
    static void registerProperties(
            DynamicPropertyRegistry registry
    ) {
        registry.add(
                "hrbank.file.storage-path",
                STORAGE_PATH::toString
        );
    }

    private static Path createTempDirectory() {
        try {
            return Files.createTempDirectory(
                    "hrbank-employee-profile-test-"
            );
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @AfterAll
    static void cleanUp() throws IOException {
        List<Path> paths;

        try (Stream<Path> stream =
                     Files.walk(STORAGE_PATH)) {

            paths = stream
                    .sorted(Comparator.reverseOrder())
                    .toList();
        }

        for (Path path : paths) {
            Files.deleteIfExists(path);
        }
    }

    @Test
    @DisplayName("직원 프로필 이미지 통합 테스트 환경이 정상적으로 구성된다")
    void contextLoads() {
        // Then
        assertThat(employeeService).isNotNull();
        assertThat(employeeRepository).isNotNull();
        assertThat(departmentRepository).isNotNull();
        assertThat(binaryContentRepository).isNotNull();
        assertThat(fileService).isNotNull();
        assertThat(transactionManager).isNotNull();
        assertThat(STORAGE_PATH).isDirectory();
    }
}