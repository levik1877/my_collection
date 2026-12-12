package ru.MyCollection.App.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import ru.MyCollection.App.exception.ValidationErrorMessage;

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
    @NotNull(message = ValidationErrorMessage.NOT_NULL)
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
    @NotBlank(message = ValidationErrorMessage.NOT_BLANK)
    @Size(max = 255, message = ValidationErrorMessage.SIZE_MAX)
    String publicName;
    UploadedFileEntity coverFile;
    UploadedFileEntity avatarFile;
    LocationEntity location;
    Integer reputation;
    String description;
    LocalDate updateAt;
    Boolean isDeleted;
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    Long communityId;
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    Long subscriberCount;
}
