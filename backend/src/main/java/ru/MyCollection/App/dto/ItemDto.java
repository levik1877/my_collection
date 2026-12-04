package ru.MyCollection.App.dto;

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
    @NotNull
    CollectionEntity collectionId;
    @NotNull
    UserEntity user;
    @NotBlank
    @Size(max = 255)
    String name;
    String description;
    @NotNull
    VisibilityStatus visibility;
    @NotNull
    ItemStatus status;
    OffsetDateTime createdAt;
    OffsetDateTime updatedAt;
    Collection<@NotNull TagEntity> tags;
    Collection<@NotNull UploadedFileEntity> images;
    Long likeCount;
    Boolean isDeleted;
}
