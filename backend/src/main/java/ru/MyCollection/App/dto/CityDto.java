package ru.MyCollection.App.dto;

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
    @NotNull
    CountryEntity country;
    @NotBlank
    @Size(max = 255)
    String name;
    Boolean isDeleted;
}

