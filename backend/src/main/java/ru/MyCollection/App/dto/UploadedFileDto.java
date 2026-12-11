package ru.MyCollection.App.dto;

import ru.MyCollection.App.exception.ValidationErrorMessage;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import ru.MyCollection.App.model.FileTypeEntity;
import ru.MyCollection.App.model.UserEntity;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.time.OffsetDateTime;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class UploadedFileDto {
    Long id;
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
    UserEntity uploader;
    String uri;
    @NotBlank(message = ValidationErrorMessage.NOT_BLANK)
    @Size(max = 255, message = ValidationErrorMessage.SIZE_MAX)
    String name;
    FileTypeEntity type;
    Long sizeByte;
    OffsetDateTime createdAt;
    Boolean isDeleted;
}

