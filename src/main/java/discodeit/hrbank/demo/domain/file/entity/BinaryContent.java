package discodeit.hrbank.demo.domain.file.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Getter
@Entity
@Table(name = "files")
@NoArgsConstructor
public class BinaryContent {
    @Id
    @Column(name = "file_id")
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String fileName;
    private String fileType;
    private Long size;
    private String storagePath;
    private Instant createdAt;

    public BinaryContent(String fileName, String fileType, Long size, String storagePath) {
        this.fileName = fileName;
        this.fileType = fileType;
        this.size = size;
        this.storagePath = storagePath;
    }

}
