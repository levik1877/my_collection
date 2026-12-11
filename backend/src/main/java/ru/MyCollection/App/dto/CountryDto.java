package ru.MyCollection.App.dto;

import ru.MyCollection.App.exception.ValidationErrorMessage;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import ru.MyCollection.App.model.UploadedFileEntity;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class CountryDto {
    Long id;
    @NotBlank(message = ValidationErrorMessage.NOT_BLANK)
    @Size(max = 255, message = ValidationErrorMessage.SIZE_MAX)
    String name;
    UploadedFileEntity iconFile;
    Boolean isDeleted;
}

