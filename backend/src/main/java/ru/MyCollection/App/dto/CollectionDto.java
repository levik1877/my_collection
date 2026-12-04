package ru.MyCollection.App.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import ru.MyCollection.App.model.UploadedFileEntity;
import ru.MyCollection.App.model.UserEntity;
import ru.MyCollection.App.model.TagEntity;
import ru.MyCollection.App.model.entityEnums.CollectionStatus;
import java.util.Collection;

import java.time.LocalDate;
import ru.MyCollection.App.model.entityEnums.VisibilityStatus;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class CollectionDto {
    Long id;
    @NotNull
    UserEntity owner;
    @NotBlank
    @Size(max = 255)
    String name;
    String description;
    UploadedFileEntity coverFile;
    @NotNull
    VisibilityStatus visibility;
    @NotNull
    CollectionStatus status;
    LocalDate createdAt;
    LocalDate updatedAt;
    Collection<@NotNull TagEntity> tags;
    Long likeCount;
    Boolean isDeleted;
}
