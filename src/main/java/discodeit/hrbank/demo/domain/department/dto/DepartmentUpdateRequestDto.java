package discodeit.hrbank.demo.domain.department.dto;

import com.fasterxml.jackson.annotation.JsonSetter;
import lombok.Getter;

import java.time.LocalDate;

@Getter
public class DepartmentUpdateRequestDto {

    private String name;
    private String description;
    private LocalDate establishedDate;

    private boolean nameProvided;
    private boolean descriptionProvided;
    private boolean establishedDateProvided;

    @JsonSetter("name")
    public void setName(String name) {
        this.name = name;
        this.nameProvided = true;
    }

    @JsonSetter("description")
    public void setDescription(String description) {
        this.description = description;
        this.descriptionProvided = true;
    }

    @JsonSetter("establishedDate")
    public void setEstablishedDate(LocalDate establishedDate) {
        this.establishedDate = establishedDate;
        this.establishedDateProvided = true;
    }
}