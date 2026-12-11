package ru.MyCollection.App.dto;

import ru.MyCollection.App.exception.ValidationErrorMessage;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import ru.MyCollection.App.model.CountryEntity;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class CityDto {
    Long id;
    @NotNull(message = ValidationErrorMessage.NOT_NULL)
    CountryEntity country;
    @NotBlank(message = ValidationErrorMessage.NOT_BLANK)
    @Size(max = 255, message = ValidationErrorMessage.SIZE_MAX)
    String name;
    Boolean isDeleted;
}

