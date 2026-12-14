package discodeit.hrbank.demo.domain.file.repository;

import discodeit.hrbank.demo.domain.file.entity.BinaryContent;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BinaryContentRepository extends JpaRepository<BinaryContent, Long> {

}
