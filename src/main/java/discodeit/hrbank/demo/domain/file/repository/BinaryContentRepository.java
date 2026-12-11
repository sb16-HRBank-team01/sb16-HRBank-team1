package discodeit.hrbank.demo.domain.file.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import discodeit.hrbank.demo.domain.file.entity.BinaryContent;

public interface BinaryContentRepository extends JpaRepository<BinaryContent, Long> {

}
