package discodeit.hrbank.demo.domain.file.service;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.UUID;
import java.util.stream.Stream;

import discodeit.hrbank.demo.domain.file.dto.FileSaveRequestDto;
import discodeit.hrbank.demo.domain.file.dto.FileSaveResponseDto;
import discodeit.hrbank.demo.domain.file.repository.BinaryContentRepository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:file-delete-fk-test;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=none",
        "spring.sql.init.mode=always",
        "spring.sql.init.schema-locations=classpath:schema.sql",
        "spring.sql.init.data-locations=optional:classpath:no-test-data.sql"
})
@ActiveProfiles("local")
class FileDeleteForeignKeyTest {

    private static final Path STORAGE_DIRECTORY =
            createTempDirectory();

    @Autowired
    private FileService fileService;

    @Autowired
    private BinaryContentRepository binaryContentRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @DynamicPropertySource
    static void registerProperties(
            DynamicPropertyRegistry registry
    ) {
        registry.add(
                "hrbank.file.storage-path",
                STORAGE_DIRECTORY::toString
        );
    }

    private static Path createTempDirectory() {
        try {
            return Files.createTempDirectory(
                    "file-delete-fk-test-"
            );
        } catch (IOException e) {
            throw new IllegalStateException(
                    "Failed to create test directory.",
                    e
            );
        }
    }

    @AfterAll
    static void cleanUp() throws IOException {
        try (Stream<Path> paths =
                     Files.walk(STORAGE_DIRECTORY)) {

            for (Path path : paths
                    .sorted(Comparator.reverseOrder())
                    .toList()) {

                Files.deleteIfExists(path);
            }
        }
    }

    @Test
    @DisplayName("직원이 참조 중인 프로필 이미지는 삭제할 수 없다")
    void deleteEmployeeProfileImage() throws IOException {
        // Given
        byte[] data = {1, 2, 3};

        FileSaveResponseDto savedFile = fileService.save(
                new FileSaveRequestDto(
                        "profile.png",
                        "image/png",
                        data
                )
        );

        Long fileId = savedFile.id();
        String storagePath = getStoragePath(fileId);

        String uniqueValue = UUID.randomUUID().toString();
        String departmentName = "Test-" + uniqueValue;
        String employeeNumber = "EMP-" + uniqueValue;

        jdbcTemplate.update("""
                        INSERT INTO departments (
                            name,
                            established_date
                        )
                        VALUES (?, CURRENT_DATE)
                        """,
                departmentName
        );

        Long departmentId = jdbcTemplate.queryForObject("""
                        SELECT id
                        FROM departments
                        WHERE name = ?
                        """,
                Long.class,
                departmentName
        );

        jdbcTemplate.update("""
                        INSERT INTO employees (
                            employee_number,
                            name,
                            email,
                            department_id,
                            position,
                            hire_date,
                            status,
                            profile_image_id
                        )
                        VALUES (?, ?, ?, ?, ?, CURRENT_DATE, ?, ?)
                        """,
                employeeNumber,
                "Test Employee",
                uniqueValue + "@example.com",
                departmentId,
                "Developer",
                "ACTIVE",
                fileId
        );

        // When & Then
        assertThatThrownBy(
                () -> fileService.delete(fileId)
        ).isInstanceOf(
                DataIntegrityViolationException.class
        );

        assertFilePreserved(
                fileId,
                storagePath,
                data
        );
    }

    @Test
    @DisplayName("백업 이력에서 참조 중인 파일은 삭제할 수 없다")
    void deleteReferencedBackupFile() throws IOException {
        // Given
        byte[] data = {4, 5, 6};

        FileSaveResponseDto savedFile = fileService.save(
                new FileSaveRequestDto(
                        "backup.csv",
                        "text/csv",
                        data
                )
        );

        Long fileId = savedFile.id();
        String storagePath = getStoragePath(fileId);

        jdbcTemplate.update("""
                        INSERT INTO backup_histories (
                            worker,
                            started_at,
                            ended_at,
                            status,
                            file_id
                        )
                        VALUES (
                            ?,
                            CURRENT_TIMESTAMP,
                            CURRENT_TIMESTAMP,
                            ?,
                            ?
                        )
                        """,
                "Test Worker",
                "COMPLETED",
                fileId
        );

        // When & Then
        assertThatThrownBy(
                () -> fileService.delete(fileId)
        ).isInstanceOf(
                DataIntegrityViolationException.class
        );

        assertFilePreserved(
                fileId,
                storagePath,
                data
        );
    }

    private String getStoragePath(Long fileId) {
        return binaryContentRepository.findById(fileId)
                .orElseThrow()
                .getStoragePath();
    }

    private void assertFilePreserved(
            Long fileId,
            String storagePath,
            byte[] originalData
    ) throws IOException {

        Path originalFile =
                STORAGE_DIRECTORY.resolve(storagePath);

        Path trashFile = STORAGE_DIRECTORY
                .resolve(".trash")
                .resolve(storagePath);

        assertThat(
                binaryContentRepository.existsById(fileId)
        ).isTrue();

        assertThat(originalFile).isRegularFile();

        assertThat(
                Files.readAllBytes(originalFile)
        ).isEqualTo(originalData);

        assertThat(trashFile).doesNotExist();
    }
}