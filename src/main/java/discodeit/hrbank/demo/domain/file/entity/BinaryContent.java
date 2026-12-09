package discodeit.hrbank.demo.domain.file.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;

@Getter
@Entity
@Table(name = "file")
public class BinaryContent {
    @Id
    @Column(name = "file_id")
    private Long id;
}
