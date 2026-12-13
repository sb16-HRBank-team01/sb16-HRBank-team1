package discodeit.hrbank.demo.domain.employee.entity;

import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.Instant;
import java.time.LocalDate;
import java.time.Year;
import java.util.UUID;

import discodeit.hrbank.demo.domain.department.entity.Department;
import discodeit.hrbank.demo.domain.file.entity.BinaryContent;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;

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

    public void update(
            String name,
            String email,
            Department department,
            String position,
            LocalDate hireDate,
            EmployeeStatus status
    ) {
        if (name != null) {
            this.name = name;
        }

        if (email != null) {
            this.email = email;
        }

        if (department != null) {
            this.department = department;
        }

        if (position != null) {
            this.position = position;
        }

        if (hireDate != null) {
            this.hireDate = hireDate;
        }

        if (status != null) {
            this.status = status;
        }
    }

    public void updateProfileImage(BinaryContent profileImage) {
        this.profileImage = profileImage;
    }
}