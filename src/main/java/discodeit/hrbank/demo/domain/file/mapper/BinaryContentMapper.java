package discodeit.hrbank.demo.domain.file.mapper;

import org.mapstruct.Mapper;

import discodeit.hrbank.demo.domain.file.dto.BinaryContentResponseDto;
import discodeit.hrbank.demo.domain.file.entity.BinaryContent;

@Mapper(componentModel = "spring")
public interface BinaryContentMapper {
    BinaryContentResponseDto toDto(BinaryContent binaryContent);
}
