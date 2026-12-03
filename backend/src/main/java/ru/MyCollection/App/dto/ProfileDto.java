package ru.MyCollection.App.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import ru.MyCollection.App.model.LocationEntity;
import ru.MyCollection.App.model.UploadedFileEntity;
import ru.MyCollection.App.model.UserEntity;

import java.time.LocalDate;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class ProfileDto {
    Long id;
    @NotNull
    @Positive
    UserEntity owner;
    @NotBlank
    @Size(max = 255)
    String publicName;
    @Positive
    UploadedFileEntity coverFile;
    @Positive
    UploadedFileEntity avatarFile;
    @Positive
    LocationEntity location;
    Integer reputation;
    String description;
    LocalDate updateAt;
    Boolean isDeleted;
}
