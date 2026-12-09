package discodeit.hrbank.demo.domain.backup.service;

import discodeit.hrbank.demo.domain.backup.dto.BackupHistoryDto;
import discodeit.hrbank.demo.domain.employee.entity.Employee;
import discodeit.hrbank.demo.domain.employee.repository.EmployeeRepository;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.io.BufferedWriter;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Iterator;
import java.util.stream.Stream;

@Component
@RequiredArgsConstructor
public class BackupCsvManager {
    private final EmployeeRepository employeeRepository;
    private final EntityManager em;
    private static final DateTimeFormatter FILE_TIMESTAMP_FORMATTER =
            DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss").withZone(ZoneId.of("Asia/Seoul"));

    @Transactional(readOnly = true)
    public Path exportCsv(BackupHistoryDto historyDto) {
        String fileName = createBackupFileName(historyDto.worker(), historyDto.startedAtFrom());
        Path tempFile = null;

        try {
            Path baseDir = Paths.get(".hrbank");
            Files.createDirectories(baseDir);
            tempFile = baseDir.resolve(fileName);

            try (Stream<Employee> employeeStream = employeeRepository.streamAllBy();
                 BufferedWriter writer = Files.newBufferedWriter(tempFile, StandardCharsets.UTF_8)) {

                writer.write("ID,사번,이름,이메일,부서,직급,입사일,고용일,상태,프로필ID,생성일,수정일");
                writer.newLine();

                Iterator<Employee> iterator = employeeStream.iterator();
                int count = 0;

                while (iterator.hasNext()) {
                    Employee emp = iterator.next();
                    writer.write(toCsvLine(emp));
                    writer.newLine();

                    if (++count % 1000 == 0) {
                        writer.flush();
                        em.clear();
                    }
                }
                writer.flush();
            }
            return tempFile;

        } catch (Exception e) {
            if (tempFile != null) {
                try {
                    Files.deleteIfExists(tempFile);
                } catch (IOException ioException) {
                    throw new UncheckedIOException(ioException);
                }
            }
            throw new RuntimeException(e);
        }
    }

    private String createBackupFileName(String worker, Instant startedAtFrom) {
        String backupType = "system".equalsIgnoreCase(worker) ? "auto" : "manual";
        String timestamp = FILE_TIMESTAMP_FORMATTER.format(startedAtFrom);

        return String.format("hrbank_backup_%s_%s.csv", backupType, timestamp);
    }

    private String toCsvLine(Employee emp) {
        return String.join(",",
                String.valueOf(emp.getId()),
                emp.getEmployeeNumber(),
                emp.getName(),
                emp.getEmail(),
                emp.getDepartment().getName(),
                emp.getPosition(),
                emp.getHireDate().toString(),
                emp.getStatus().name(),
                emp.getProfileImage() != null ? emp.getProfileImage().getId().toString() : null,
                emp.getCreatedAt().toString(),
                emp.getUpdatedAt().toString()
        );
    }
}
