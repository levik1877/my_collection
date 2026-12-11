package ru.MyCollection.App.dto;

import ru.MyCollection.App.exception.ValidationErrorMessage;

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
    @NotNull(message = ValidationErrorMessage.NOT_NULL)
    UserEntity owner;
    @NotBlank(message = ValidationErrorMessage.NOT_BLANK)
    @Size(max = 255, message = ValidationErrorMessage.SIZE_MAX)
    String name;
    String description;
    UploadedFileEntity coverFile;
    @NotNull(message = ValidationErrorMessage.NOT_NULL)
    VisibilityStatus visibility;
    @NotNull(message = ValidationErrorMessage.NOT_NULL)
    CollectionStatus status;
    LocalDate createdAt;
    LocalDate updatedAt;
    Collection<@NotNull(message = ValidationErrorMessage.NOT_NULL) TagEntity> tags;
    Long likeCount;
    Boolean isDeleted;
}
