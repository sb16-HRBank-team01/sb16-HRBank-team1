package discodeit.hrbank.demo.domain.employee.service;

import discodeit.hrbank.demo.domain.department.entity.Department;
import discodeit.hrbank.demo.domain.department.repository.DepartmentRepository;
import discodeit.hrbank.demo.domain.employee.dto.EmployeeCreateRequestDto;
import discodeit.hrbank.demo.domain.employee.dto.EmployeeResponseDto;
import discodeit.hrbank.demo.domain.employee.dto.EmployeeUpdateRequestDto;
import discodeit.hrbank.demo.domain.employee.entity.EmployeeStatus;
import discodeit.hrbank.demo.domain.employee.repository.EmployeeRepository;
import discodeit.hrbank.demo.domain.file.dto.FileDownloadResponseDto;
import discodeit.hrbank.demo.domain.file.dto.FileSaveRequestDto;
import discodeit.hrbank.demo.domain.file.entity.BinaryContent;
import discodeit.hrbank.demo.domain.file.repository.BinaryContentRepository;
import discodeit.hrbank.demo.domain.file.service.FileService;
import discodeit.hrbank.demo.domain.history.repository.EmployeeChangeHistoryRepository;
import discodeit.hrbank.demo.global.exception.BusinessLogicException;
import discodeit.hrbank.demo.global.exception.ExceptionCode;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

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

    @Autowired
    private EmployeeChangeHistoryRepository historyRepository;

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
                        imageRequest,
                        "127.0.0.1"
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
                .isEqualTo(imageData.length);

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
                        null,
                        "127.0.0.1"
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

    @Test
    @DisplayName("프로필 이미지 미전송 시 기존 이미지를 유지한다")
    void updateWithoutProfileImage() throws IOException {
        // Given
        EmployeeResponseDto employee =
                createEmployeeWithImage();

        Long oldImageId = employee.profileImageId();

        BinaryContent oldImage =
                binaryContentRepository
                        .findById(oldImageId)
                        .orElseThrow();

        Path oldFile = STORAGE_PATH.resolve(
                oldImage.getStoragePath()
        );

        byte[] oldData = Files.readAllBytes(oldFile);

        long beforeFileCount =
                binaryContentRepository.count();

        EmployeeUpdateRequestDto request =
                new EmployeeUpdateRequestDto(
                        "수정된 직원",
                        null,
                        null,
                        null,
                        null,
                        null,
                        "직원 이름 수정"
                );

        // When
        EmployeeResponseDto updatedEmployee =
                employeeService.update(
                        employee.id(),
                        request,
                        null,
                        "127.0.0.1"
                );

        // Then
        assertThat(updatedEmployee.name())
                .isEqualTo("수정된 직원");

        assertThat(updatedEmployee.profileImageId())
                .isEqualTo(oldImageId);

        assertThat(employeeService.findById(
                employee.id()
        ).profileImageId()).isEqualTo(oldImageId);

        assertThat(binaryContentRepository.existsById(
                oldImageId
        )).isTrue();

        assertThat(binaryContentRepository.count())
                .isEqualTo(beforeFileCount);

        assertThat(oldFile).exists();

        assertThat(Files.readAllBytes(oldFile))
                .isEqualTo(oldData);
    }

    @Test
    @DisplayName("새로운 프로필 이미지로 교체한다")
    void replaceProfileImage() throws IOException {
        // Given
        EmployeeResponseDto employee =
                createEmployeeWithImage();

        Long oldImageId = employee.profileImageId();

        byte[] newData = new byte[]{5, 6, 7, 8};

        FileSaveRequestDto imageRequest =
                new FileSaveRequestDto(
                        "new-profile.png",
                        "image/png",
                        newData
                );

        EmployeeUpdateRequestDto request =
                createImageUpdateRequest();

        // When
        EmployeeResponseDto updatedEmployee =
                employeeService.update(
                        employee.id(),
                        request,
                        imageRequest,
                        "127.0.0.1"
                );

        // Then
        Long newImageId =
                updatedEmployee.profileImageId();

        assertThat(newImageId)
                .isNotNull()
                .isNotEqualTo(oldImageId);

        assertThat(employeeService.findById(
                employee.id()
        ).profileImageId()).isEqualTo(newImageId);

        BinaryContent newImage =
                binaryContentRepository
                        .findById(newImageId)
                        .orElseThrow();

        assertThat(newImage.getFileName())
                .isEqualTo("new-profile.png");

        assertThat(newImage.getFileType())
                .isEqualTo("image/png");

        assertThat(newImage.getSize())
                .isEqualTo(newData.length);

        Path newFile = STORAGE_PATH.resolve(
                newImage.getStoragePath()
        );

        assertThat(newFile).exists();

        assertThat(Files.readAllBytes(newFile))
                .isEqualTo(newData);
    }

    @Test
    @DisplayName("이미지 교체 성공 시 기존 파일과 메타데이터를 삭제한다")
    void deleteOldProfileImage() {
        // Given
        EmployeeResponseDto employee =
                createEmployeeWithImage();

        Long oldImageId = employee.profileImageId();

        BinaryContent oldImage =
                binaryContentRepository
                        .findById(oldImageId)
                        .orElseThrow();

        Path oldFile = STORAGE_PATH.resolve(
                oldImage.getStoragePath()
        );

        Path trashFile = STORAGE_PATH
                .resolve(".trash")
                .resolve(oldImage.getStoragePath());

        assertThat(oldFile).exists();

        long beforeFileCount =
                binaryContentRepository.count();

        FileSaveRequestDto imageRequest =
                new FileSaveRequestDto(
                        "replacement.png",
                        "image/png",
                        new byte[]{9, 8, 7, 6}
                );

        // When
        EmployeeResponseDto updatedEmployee =
                employeeService.update(
                        employee.id(),
                        createImageUpdateRequest(),
                        imageRequest,
                        "127.0.0.1"
                );

        // Then
        assertThat(updatedEmployee.profileImageId())
                .isNotNull()
                .isNotEqualTo(oldImageId);

        assertThat(binaryContentRepository.existsById(
                oldImageId
        )).isFalse();

        assertThat(binaryContentRepository.existsById(
                updatedEmployee.profileImageId()
        )).isTrue();

        assertThat(binaryContentRepository.count())
                .isEqualTo(beforeFileCount);

        assertThat(oldFile).doesNotExist();

        assertThat(trashFile).doesNotExist();
    }

    @Test
    @DisplayName("퇴사 처리 시 기존 프로필 이미지를 유지한다")
    void retainProfileImageOnResignation() throws IOException {
        // Given
        EmployeeResponseDto employee =
                createEmployeeWithImage();

        Long oldImageId = employee.profileImageId();

        BinaryContent oldImage =
                binaryContentRepository
                        .findById(oldImageId)
                        .orElseThrow();

        Path oldFile = STORAGE_PATH.resolve(
                oldImage.getStoragePath()
        );

        byte[] oldData = Files.readAllBytes(oldFile);

        long beforeFileCount =
                binaryContentRepository.count();

        assertThat(employee.status())
                .isEqualTo(EmployeeStatus.ACTIVE);

        EmployeeUpdateRequestDto request =
                new EmployeeUpdateRequestDto(
                        null,
                        null,
                        null,
                        null,
                        null,
                        EmployeeStatus.RESIGNED,
                        "퇴사 처리"
                );

        // When
        EmployeeResponseDto updatedEmployee =
                employeeService.update(
                        employee.id(),
                        request,
                        null,
                        "127.0.0.1"
                );

        // Then
        assertThat(updatedEmployee.status())
                .isEqualTo(EmployeeStatus.RESIGNED);

        assertThat(updatedEmployee.profileImageId())
                .isEqualTo(oldImageId);

        assertThat(employeeRepository.existsById(
                employee.id()
        )).isTrue();

        EmployeeResponseDto savedEmployee =
                employeeService.findById(employee.id());

        assertThat(savedEmployee.status())
                .isEqualTo(EmployeeStatus.RESIGNED);

        assertThat(savedEmployee.profileImageId())
                .isEqualTo(oldImageId);

        assertThat(binaryContentRepository.existsById(
                oldImageId
        )).isTrue();

        assertThat(binaryContentRepository.count())
                .isEqualTo(beforeFileCount);

        assertThat(oldFile).exists();

        assertThat(Files.readAllBytes(oldFile))
                .isEqualTo(oldData);
    }

    @Test
    @DisplayName("직원 프로필 이미지를 다운로드한다")
    void downloadProfileImage() {
        // Given
        EmployeeResponseDto employee = createEmployeeWithImage();
        Long imageId = employeeService.findById(employee.id()).profileImageId();

        // When
        FileDownloadResponseDto response = fileService.download(imageId);

        // Then
        assertThat(response.id()).isEqualTo(imageId);
        assertThat(response.fileName()).isEqualTo("profile.png");
        assertThat(response.fileType()).isEqualTo("image/png");
        assertThat(response.size()).isEqualTo(4L);
        assertThat(response.data()).isEqualTo(new byte[]{1, 2, 3, 4});
    }

    @Test
    @DisplayName("직원 삭제 시 프로필 이미지와 메타데이터를 삭제한다")
    void deleteEmployeeWithProfileImage() {
        // Given
        EmployeeResponseDto employee = createEmployeeWithImage();
        Long imageId = employee.profileImageId();
        BinaryContent image = binaryContentRepository.findById(imageId).orElseThrow();
        Path imageFile = STORAGE_PATH.resolve(image.getStoragePath());
        Path trashFile = STORAGE_PATH.resolve(".trash").resolve(image.getStoragePath());
        long beforeFileCount = binaryContentRepository.count();
        assertThat(imageFile).exists();

        // When
        employeeService.delete(employee.id(), "직원 삭제", "127.0.0.1");

        // Then
        assertThat(employeeRepository.existsById(employee.id())).isFalse();
        assertThat(binaryContentRepository.existsById(imageId)).isFalse();
        assertThat(binaryContentRepository.count()).isEqualTo(beforeFileCount - 1);
        assertThat(imageFile).doesNotExist();
        assertThat(trashFile).doesNotExist();
    }

    @Test
    @DisplayName("이미지가 없는 직원을 삭제해도 다른 직원의 이미지는 유지한다")
    void deleteEmployeeWithoutProfileImage() throws IOException {
        // Given
        EmployeeResponseDto otherEmployee = createEmployeeWithImage();
        Long otherImageId = otherEmployee.profileImageId();
        BinaryContent otherImage = binaryContentRepository.findById(otherImageId).orElseThrow();
        Path otherFile = STORAGE_PATH.resolve(otherImage.getStoragePath());
        byte[] otherData = Files.readAllBytes(otherFile);
        Department department = createDepartment();
        EmployeeResponseDto employee = employeeService.create(
                createEmployeeRequest(department.getId()), null, "127.0.0.1");
        long beforeFileCount = binaryContentRepository.count();
        assertThat(employee.profileImageId()).isNull();

        // When
        employeeService.delete(employee.id(), "직원 삭제", "127.0.0.1");

        // Then
        assertThat(employeeRepository.existsById(employee.id())).isFalse();
        assertThat(employeeService.findById(otherEmployee.id()).profileImageId()).isEqualTo(otherImageId);
        assertThat(binaryContentRepository.existsById(otherImageId)).isTrue();
        assertThat(binaryContentRepository.count()).isEqualTo(beforeFileCount);
        assertThat(Files.readAllBytes(otherFile)).isEqualTo(otherData);
    }

    @Test
    @DisplayName("직원 등록 롤백 시 직원과 신규 파일을 제거한다")
    void rollbackEmployeeCreation() {
        // Given
        Department department = createDepartment();
        long employeeCount = employeeRepository.count();
        long fileCount = binaryContentRepository.count();
        FileSaveRequestDto image = new FileSaveRequestDto(
                "rollback.png", "image/png", new byte[]{1, 2, 3});

        // When
        Path path = new TransactionTemplate(transactionManager).execute(status -> {
            EmployeeResponseDto employee = employeeService.create(
                    createEmployeeRequest(department.getId()), image, "127.0.0.1");
            BinaryContent file = binaryContentRepository
                    .findById(employee.profileImageId()).orElseThrow();
            Path savedPath = STORAGE_PATH.resolve(file.getStoragePath());
            assertThat(savedPath).exists();
            assertThat(employeeRepository.existsById(employee.id())).isTrue();
            status.setRollbackOnly();
            return savedPath;
        });

        // Then
        assertThat(employeeRepository.count()).isEqualTo(employeeCount);
        assertThat(binaryContentRepository.count()).isEqualTo(fileCount);
        assertThat(path).doesNotExist();
    }

    @Test
    @DisplayName("이미지 교체 롤백 시 기존 이미지를 복구한다")
    void rollbackProfileImageReplacement() throws IOException {
        // Given
        EmployeeResponseDto employee = createEmployeeWithImage();
        Long oldId = employee.profileImageId();
        BinaryContent oldImage = binaryContentRepository.findById(oldId).orElseThrow();
        Path oldPath = STORAGE_PATH.resolve(oldImage.getStoragePath());
        Path trashPath = STORAGE_PATH.resolve(".trash").resolve(oldImage.getStoragePath());
        byte[] oldData = Files.readAllBytes(oldPath);
        long fileCount = binaryContentRepository.count();

        // When
        Path newPath = new TransactionTemplate(transactionManager).execute(status -> {
            EmployeeResponseDto updated = employeeService.update(employee.id(),
                    createImageUpdateRequest(), new FileSaveRequestDto(
                            "rollback-new.png", "image/png", new byte[]{5, 6, 7}),
                    "127.0.0.1");
            assertThat(updated.profileImageId()).isNotEqualTo(oldId);
            BinaryContent newImage = binaryContentRepository
                    .findById(updated.profileImageId()).orElseThrow();
            Path path = STORAGE_PATH.resolve(newImage.getStoragePath());
            assertThat(path).exists();
            assertThat(oldPath).doesNotExist();
            assertThat(trashPath).exists();
            status.setRollbackOnly();
            return path;
        });

        // Then
        assertThat(employeeService.findById(employee.id()).profileImageId()).isEqualTo(oldId);
        assertThat(binaryContentRepository.existsById(oldId)).isTrue();
        assertThat(binaryContentRepository.count()).isEqualTo(fileCount);
        assertThat(newPath).doesNotExist();
        assertThat(trashPath).doesNotExist();
        assertThat(Files.readAllBytes(oldPath)).isEqualTo(oldData);
    }

    @Test
    @DisplayName("직원 삭제 롤백 시 직원과 이미지를 복구한다")
    void rollbackEmployeeDeletion() throws IOException {
        // Given
        EmployeeResponseDto employee = createEmployeeWithImage();
        Long imageId = employee.profileImageId();
        BinaryContent image = binaryContentRepository.findById(imageId).orElseThrow();
        Path path = STORAGE_PATH.resolve(image.getStoragePath());
        Path trashPath = STORAGE_PATH.resolve(".trash").resolve(image.getStoragePath());
        byte[] data = Files.readAllBytes(path);
        long employeeCount = employeeRepository.count();
        long fileCount = binaryContentRepository.count();

        // When
        new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
            employeeService.delete(employee.id(), "삭제 롤백", "127.0.0.1");
            assertThat(employeeRepository.existsById(employee.id())).isFalse();
            assertThat(binaryContentRepository.existsById(imageId)).isFalse();
            assertThat(path).doesNotExist();
            assertThat(trashPath).exists();
            status.setRollbackOnly();
        });

        // Then
        assertThat(employeeRepository.count()).isEqualTo(employeeCount);
        assertThat(binaryContentRepository.count()).isEqualTo(fileCount);
        assertThat(employeeService.findById(employee.id()).profileImageId()).isEqualTo(imageId);
        assertThat(binaryContentRepository.existsById(imageId)).isTrue();
        assertThat(trashPath).doesNotExist();
        assertThat(Files.readAllBytes(path)).isEqualTo(data);
    }

    @Test
    @DisplayName("직원 수정 롤백 시 변경 이력도 제거한다")
    void rollbackEmployeeChangeHistory() {
        // Given
        EmployeeResponseDto employee = createEmployeeWithImage();
        long historyCount = historyRepository.count();
        EmployeeUpdateRequestDto request = new EmployeeUpdateRequestDto(
                "롤백할 이름", null, null, null, null, null, "변경 이력 롤백");

        // When
        new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
            EmployeeResponseDto updated = employeeService.update(
                    employee.id(), request, null, "127.0.0.1");
            assertThat(updated.name()).isEqualTo("롤백할 이름");
            assertThat(historyRepository.count()).isEqualTo(historyCount + 1);
            status.setRollbackOnly();
        });

        // Then
        assertThat(historyRepository.count()).isEqualTo(historyCount);
        assertThat(employeeService.findById(employee.id()).name()).isEqualTo(employee.name());
    }

    @Test
    @DisplayName("잘못된 프로필 이미지 정보로 직원 등록 시 공통 예외가 발생한다")
    void rejectInvalidProfileImageOnCreation() {
        // Given
        Department department = createDepartment();
        EmployeeCreateRequestDto request = createEmployeeRequest(department.getId());
        long employeeCount = employeeRepository.count();
        long fileCount = binaryContentRepository.count();
        long historyCount = historyRepository.count();
        FileSaveRequestDto image = new FileSaveRequestDto(
                "", "image/png", new byte[]{1, 2, 3});

        // When & Then
        assertThatThrownBy(() -> employeeService.create(request, image, "127.0.0.1"))
                .isInstanceOfSatisfying(BusinessLogicException.class, exception -> {
                    assertThat(exception.getExceptionCode()).isEqualTo(ExceptionCode.INVALID_FILE_REQUEST);
                    assertThat(exception.getDetails()).isNotBlank();
                })
                .hasMessage("Invalid file save request.");
        assertThat(employeeRepository.count()).isEqualTo(employeeCount);
        assertThat(binaryContentRepository.count()).isEqualTo(fileCount);
        assertThat(historyRepository.count()).isEqualTo(historyCount);
    }

    @Test
    @DisplayName("잘못된 이미지로 교체 시 기존 직원 정보와 이미지를 유지한다")
    void rejectInvalidProfileImageOnUpdate() throws IOException {
        // Given
        EmployeeResponseDto employee = createEmployeeWithImage();
        Long oldId = employee.profileImageId();
        BinaryContent oldImage = binaryContentRepository.findById(oldId).orElseThrow();
        Path oldPath = STORAGE_PATH.resolve(oldImage.getStoragePath());
        byte[] oldData = Files.readAllBytes(oldPath);
        long fileCount = binaryContentRepository.count();
        long historyCount = historyRepository.count();
        EmployeeUpdateRequestDto request = new EmployeeUpdateRequestDto(
                "변경할 이름", null, null, null, null, null, "이미지 교체 실패");
        FileSaveRequestDto image = new FileSaveRequestDto(
                "", "image/png", new byte[]{5, 6, 7});

        // When & Then
        assertThatThrownBy(() -> employeeService.update(employee.id(), request, image, "127.0.0.1"))
                .isInstanceOfSatisfying(BusinessLogicException.class, exception -> {
                    assertThat(exception.getExceptionCode()).isEqualTo(ExceptionCode.INVALID_FILE_REQUEST);
                    assertThat(exception.getDetails()).isNotBlank();
                })
                .hasMessage("Invalid file save request.");
        EmployeeResponseDto saved = employeeService.findById(employee.id());
        assertThat(saved.name()).isEqualTo(employee.name());
        assertThat(saved.profileImageId()).isEqualTo(oldId);
        assertThat(binaryContentRepository.existsById(oldId)).isTrue();
        assertThat(binaryContentRepository.count()).isEqualTo(fileCount);
        assertThat(historyRepository.count()).isEqualTo(historyCount);
        assertThat(Files.readAllBytes(oldPath)).isEqualTo(oldData);
    }

    @Test
    @DisplayName("실제 프로필 이미지가 없으면 다운로드 공통 예외가 발생한다")
    void downloadMissingProfileImage() throws IOException {
        // Given
        EmployeeResponseDto employee = createEmployeeWithImage();
        Long imageId = employee.profileImageId();
        BinaryContent image = binaryContentRepository.findById(imageId).orElseThrow();
        Files.delete(STORAGE_PATH.resolve(image.getStoragePath()));

        // When & Then
        assertThatThrownBy(() -> fileService.download(imageId))
                .isInstanceOfSatisfying(BusinessLogicException.class, exception -> {
                    assertThat(exception.getExceptionCode()).isEqualTo(ExceptionCode.STORED_FILE_NOT_FOUND);
                    assertThat(exception.getDetails()).isNull();
                })
                .hasMessage("Stored file not found.")
                .hasCauseInstanceOf(NoSuchFileException.class);
        assertThat(binaryContentRepository.existsById(imageId)).isTrue();
        assertThat(employeeService.findById(employee.id()).profileImageId()).isEqualTo(imageId);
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

    private EmployeeResponseDto createEmployeeWithImage() {
        Department department = createDepartment();

        EmployeeCreateRequestDto employeeRequest =
                createEmployeeRequest(department.getId());

        FileSaveRequestDto imageRequest =
                new FileSaveRequestDto(
                        "profile.png",
                        "image/png",
                        new byte[]{1, 2, 3, 4}
                );

        return employeeService.create(
                employeeRequest,
                imageRequest,
                "127.0.0.1"
        );
    }

    private EmployeeUpdateRequestDto createImageUpdateRequest() {
        return new EmployeeUpdateRequestDto(
                null,
                null,
                null,
                null,
                null,
                null,
                "프로필 이미지 교체"
        );
    }
}
