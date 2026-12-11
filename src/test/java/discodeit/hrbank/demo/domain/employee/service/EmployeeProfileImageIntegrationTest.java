package discodeit.hrbank.demo.domain.employee.service;

import discodeit.hrbank.demo.domain.department.entity.Department;
import discodeit.hrbank.demo.domain.department.repository.DepartmentRepository;
import discodeit.hrbank.demo.domain.employee.dto.EmployeeCreateRequestDto;
import discodeit.hrbank.demo.domain.employee.dto.EmployeeResponseDto;
import discodeit.hrbank.demo.domain.employee.repository.EmployeeRepository;
import discodeit.hrbank.demo.domain.file.dto.FileSaveRequestDto;
import discodeit.hrbank.demo.domain.file.entity.BinaryContent;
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
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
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

    @Test
    @DisplayName("직원 등록 시 프로필 이미지와 메타데이터를 저장한다")
    void createEmployeeWithProfileImage() throws IOException {
        // Given
        Department department = createDepartment();

        EmployeeCreateRequestDto employeeRequest =
                createEmployeeRequest(department.getId());

        byte[] imageData = new byte[]{1, 2, 3, 4};

        FileSaveRequestDto imageRequest =
                new FileSaveRequestDto(
                        "profile.png",
                        "image/png",
                        imageData
                );

        // When
        EmployeeResponseDto response =
                employeeService.create(
                        employeeRequest,
                        imageRequest
                );

        // Then
        assertThat(response.id()).isNotNull();

        assertThat(response.profileImageId())
                .isNotNull();

        assertThat(employeeRepository.existsById(
                response.id()
        )).isTrue();

        EmployeeResponseDto savedEmployee =
                employeeService.findById(response.id());

        assertThat(savedEmployee.profileImageId())
                .isEqualTo(response.profileImageId());

        BinaryContent savedImage =
                binaryContentRepository
                        .findById(response.profileImageId())
                        .orElseThrow();

        assertThat(savedImage.getFileName())
                .isEqualTo("profile.png");

        assertThat(savedImage.getFileType())
                .isEqualTo("image/png");

        assertThat(savedImage.getSize())
                .isEqualTo((long) imageData.length);

        assertThat(savedImage.getCreatedAt())
                .isNotNull();

        Path savedFile = STORAGE_PATH.resolve(
                savedImage.getStoragePath()
        );

        assertThat(savedFile).exists();
        assertThat(savedFile).isRegularFile();

        assertThat(Files.readAllBytes(savedFile))
                .isEqualTo(imageData);
    }

    @Test
    @DisplayName("프로필 이미지 없이 직원 등록에 성공한다")
    void createEmployeeWithoutProfileImage() {
        // Given
        Department department = createDepartment();

        EmployeeCreateRequestDto employeeRequest =
                createEmployeeRequest(department.getId());

        long beforeFileCount =
                binaryContentRepository.count();

        // When
        EmployeeResponseDto response =
                employeeService.create(
                        employeeRequest,
                        null
                );

        // Then
        assertThat(response.id()).isNotNull();

        assertThat(response.profileImageId())
                .isNull();

        assertThat(employeeRepository.existsById(
                response.id()
        )).isTrue();

        assertThat(employeeService.findById(
                response.id()
        ).profileImageId()).isNull();

        assertThat(binaryContentRepository.count())
                .isEqualTo(beforeFileCount);
    }

    private Department createDepartment() {
        Department department = new Department(
                "테스트부서-" + UUID.randomUUID(),
                "프로필 이미지 통합 테스트 부서",
                LocalDate.of(2026, 1, 1)
        );

        return departmentRepository.saveAndFlush(
                department
        );
    }

    private EmployeeCreateRequestDto createEmployeeRequest(
            Long departmentId
    ) {
        return new EmployeeCreateRequestDto(
                "테스트직원",
                UUID.randomUUID() + "@example.com",
                departmentId,
                "개발자",
                LocalDate.of(2026, 1, 1),
                "프로필 이미지 통합 테스트"
        );
    }
}