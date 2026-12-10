package discodeit.hrbank.demo.domain.employee.entity;

import discodeit.hrbank.demo.domain.department.entity.Department;
import discodeit.hrbank.demo.domain.file.entity.BinaryContent;
import jakarta.persistence.*;
import lombok.Getter;

import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "employees")
@Getter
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

    private String position;

    private LocalDate hireDate;
    @Enumerated(EnumType.STRING)
    private EmployeeStatus status;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "profile_image_id", unique = true)
    private BinaryContent profileImage;

    private Instant createdAt;
    private Instant updatedAt;

}
