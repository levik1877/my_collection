package ru.MyCollection.App.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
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
    @JsonIgnoreProperties({
            "email",
            "roles",
            "emailVerifiedAt",
            "createdAt",
            "updateAt",
            "lastLoginAt",
            "isDeleted",
            "hibernateLazyInitializer",
            "handler"
    })
    UserEntity owner;
    @NotBlank
    @Size(max = 255)
    String publicName;
    UploadedFileEntity coverFile;
    UploadedFileEntity avatarFile;
    LocationEntity location;
    Integer reputation;
    String description;
    LocalDate updateAt;
    Boolean isDeleted;
    @com.fasterxml.jackson.annotation.JsonProperty(access = com.fasterxml.jackson.annotation.JsonProperty.Access.READ_ONLY)
    Long communityId;
}
