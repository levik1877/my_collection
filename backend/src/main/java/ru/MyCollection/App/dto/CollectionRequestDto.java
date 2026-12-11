package ru.MyCollection.App.dto;

import ru.MyCollection.App.exception.ValidationErrorMessage;

import jakarta.validation.constraints.*;
import lombok.Data;
import ru.MyCollection.App.model.entityEnums.*;
import java.util.Set;

@Data
public class CollectionRequestDto {
    @Size(max = 255, message = ValidationErrorMessage.SIZE_MAX)
    @Pattern(regexp = "(?s).*\\S.*", message = ValidationErrorMessage.NOT_BLANK)
    private String name;
    private String description;
    private VisibilityStatus visibility;
    private CollectionStatus status;
    @Positive(message = ValidationErrorMessage.POSITIVE)
    private Long coverFileId;
    private Set<
            @NotNull(message = ValidationErrorMessage.NOT_NULL)
            @Positive(message = ValidationErrorMessage.POSITIVE) Long> tagIds;
}

