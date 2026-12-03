package ru.MyCollection.App.dto;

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
    @NotBlank
    @Size(max = 255)
    String name;
    UploadedFileEntity iconFile;
    Boolean isDeleted;
}

