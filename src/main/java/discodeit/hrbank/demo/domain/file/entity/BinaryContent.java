package discodeit.hrbank.demo.domain.file.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;

@Getter
@Entity
@Table(name = "files")
public class BinaryContent {
    @Id
    @Column(name = "id")
    private Long id;
}