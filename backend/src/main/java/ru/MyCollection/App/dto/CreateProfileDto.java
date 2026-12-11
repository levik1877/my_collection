package ru.MyCollection.App.dto;

import ru.MyCollection.App.exception.ValidationErrorMessage;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class CreateProfileDto {
    @NotBlank(message = ValidationErrorMessage.NOT_BLANK)
    @Size(max = 255, message = ValidationErrorMessage.SIZE_MAX)
    private String publicName;
    @Positive(message = ValidationErrorMessage.POSITIVE)
    private Long avatarFileId;
    @Positive(message = ValidationErrorMessage.POSITIVE)
    private Long coverFileId;
    @Positive(message = ValidationErrorMessage.POSITIVE)
    private Long locationId;
    private String description;
}
