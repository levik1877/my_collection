package ru.MyCollection.App.dto;

import jakarta.validation.constraints.*;
import lombok.*;
import ru.MyCollection.App.model.*;
import ru.MyCollection.App.model.entityEnums.*;
import java.time.OffsetDateTime;
import java.util.Collection;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class CommunityDto {
    Long id;
    @NotBlank
    @Size(max = 255)
    String name;
    String description;
    Boolean isDeleted;
    CommunityType type;
    Long ownerId;
}

