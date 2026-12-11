package ru.MyCollection.App.dto;

import ru.MyCollection.App.exception.ValidationErrorMessage;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class UpdateProfileDto {
    @Size(max = 255, message = ValidationErrorMessage.SIZE_MAX)
    @Pattern(regexp = "(?s).*\\S.*", message = ValidationErrorMessage.NOT_BLANK)
    private String publicName;
    @Size(max = 4000, message = ValidationErrorMessage.SIZE_MAX)
    private String description;
    @Positive(message = ValidationErrorMessage.POSITIVE)
    private Long avatarFileId;
    @Positive(message = ValidationErrorMessage.POSITIVE)
    private Long coverFileId;
    @Positive(message = ValidationErrorMessage.POSITIVE)
    private Long locationId;
}
