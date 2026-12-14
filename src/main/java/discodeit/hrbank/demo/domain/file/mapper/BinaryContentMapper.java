package discodeit.hrbank.demo.domain.file.mapper;

import discodeit.hrbank.demo.domain.file.dto.BinaryContentResponseDto;
import discodeit.hrbank.demo.domain.file.entity.BinaryContent;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface BinaryContentMapper {
    BinaryContentResponseDto toDto(BinaryContent binaryContent);
}
