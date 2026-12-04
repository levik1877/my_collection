package ru.MyCollection.App.dto;

import jakarta.validation.constraints.*;
import lombok.Data;
import ru.MyCollection.App.model.entityEnums.*;
import java.util.Set;

@Data
public class CollectionRequestDto {
    @Size(max = 255)
    @Pattern(regexp = "(?s).*\\S.*")
    private String name;
    private String description;
    private VisibilityStatus visibility;
    private CollectionStatus status;
    @Positive
    private Long coverFileId;
    private Set<@NotNull @Positive Long> tagIds;
}

