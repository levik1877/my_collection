package ru.MyCollection.App.dto;

import jakarta.validation.constraints.*;
import lombok.Data;
import ru.MyCollection.App.model.entityEnums.*;
import java.util.Set;

@Data
public class ItemRequestDto {
    @Size(max = 255)
    @Pattern(regexp = "(?s).*\\S.*")
    private String name;
    private String description;
    private VisibilityStatus visibility;
    private ItemStatus status;
    @Positive
    private Long collectionId;
    private Set<@NotNull @Positive Long> imageIds;
    private Set<@NotNull @Positive Long> tagIds;
}

