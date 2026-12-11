package ru.MyCollection.App.dto;

import java.util.List;

import ru.MyCollection.App.exception.ValidationErrorMessage;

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
    @NotBlank(message = ValidationErrorMessage.NOT_BLANK)
    @Size(max = 255, message = ValidationErrorMessage.SIZE_MAX)
    String name;
    String description;
    Boolean isDeleted;
    CommunityType type;
    Long ownerId;
    Collection<TagDto> tags;
    Long avatarFileId;
    String avatarUrl;
    public CommunityDto(
            Long id,
            String name,
            String description,
            Boolean isDeleted,
            CommunityType type,
            Long ownerId
    ) {
        this(
                id,
                name,
                description,
                isDeleted,
                type,
                ownerId,
                List.of(),
                null,
                null
        );
    }
}

