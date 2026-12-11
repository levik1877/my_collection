package ru.MyCollection.App.dto;

import ru.MyCollection.App.exception.ValidationErrorMessage;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import ru.MyCollection.App.model.CollectionEntity;
import ru.MyCollection.App.model.UserEntity;
import ru.MyCollection.App.model.TagEntity;
import ru.MyCollection.App.model.UploadedFileEntity;
import java.util.Collection;

import java.time.OffsetDateTime;
import ru.MyCollection.App.model.entityEnums.ItemStatus;
import ru.MyCollection.App.model.entityEnums.VisibilityStatus;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class ItemDto {
    Long id;
    @NotNull(message = ValidationErrorMessage.NOT_NULL)
    CollectionEntity collectionId;
    @NotNull(message = ValidationErrorMessage.NOT_NULL)
    UserEntity user;
    @NotBlank(message = ValidationErrorMessage.NOT_BLANK)
    @Size(max = 255, message = ValidationErrorMessage.SIZE_MAX)
    String name;
    String description;
    @NotNull(message = ValidationErrorMessage.NOT_NULL)
    VisibilityStatus visibility;
    @NotNull(message = ValidationErrorMessage.NOT_NULL)
    ItemStatus status;
    OffsetDateTime createdAt;
    OffsetDateTime updatedAt;
    Collection<@NotNull(message = ValidationErrorMessage.NOT_NULL) TagEntity> tags;
    Collection<@NotNull(message = ValidationErrorMessage.NOT_NULL) UploadedFileEntity> images;
    Long likeCount;
    Boolean isDeleted;
}
