package discodeit.hrbank.demo.domain.employee.entity;

import discodeit.hrbank.demo.domain.department.entity.Department;
import discodeit.hrbank.demo.domain.file.entity.BinaryContent;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.Instant;
import java.time.LocalDate;
import java.time.Year;
import java.util.UUID;

@Entity
@Table(name = "employees")
@Getter
@NoArgsConstructor
@EntityListeners(AuditingEntityListener.class)
public class Employee {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String employeeNumber;

    private String name;

    @Column(nullable = false, unique = true)
    private String email;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "department_id")
    private Department department;

    @Column(nullable = false)
    private String position;

    private LocalDate hireDate;
    @Enumerated(EnumType.STRING)
    private EmployeeStatus status;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "profile_image_id", unique = true)
    private BinaryContent profileImage;

    @CreatedDate
    private Instant createdAt;

    @LastModifiedDate
    private Instant updatedAt;

    public Employee(String name, String email, Department department, String position, LocalDate hireDate, BinaryContent profileImage) {
        this.employeeNumber = generateEmployeeNumber();
        this.name = name;
        this.email = email;
        this.department = department;
        this.position = position;
        this.status = EmployeeStatus.ACTIVE;
        this.hireDate = hireDate;
        this.profileImage = profileImage;
    }

    private static String generateEmployeeNumber() {
        String random = UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        return "EMP-" + Year.now().getValue() + "-" + random;   // 예: EMP-2026-3F9A1C2B
    }

    public boolean update(String newName, String newEmail, Department newDepartment, String newPosition, LocalDate newHireDate, EmployeeStatus newStatus, BinaryContent newProfileImage) {
        boolean updated = false;
        if (newName != null && !newName.equals(this.name)) {
            this.name = newName;
            updated = true;
        }
        if (newEmail != null && !newEmail.equals(this.email)) {
            this.email = newEmail;
            updated = true;
        }
        if (newDepartment != null && !newDepartment.getId().equals(this.department.getId())) {
            this.department = newDepartment;
            updated = true;
        }
        if (newPosition != null && !newPosition.equals(this.position)) {
            this.position = newPosition;
            updated = true;
        }
        if (newHireDate != null && !newHireDate.equals(this.hireDate)) {
            this.hireDate = newHireDate;
            updated = true;
        }
        if (newStatus != null && newStatus != this.status) {
            this.status = newStatus;
            updated = true;
        }
        if (newProfileImage != null) {
            this.profileImage = newProfileImage;
            updated = true;
        }
        return updated;
    }
}
