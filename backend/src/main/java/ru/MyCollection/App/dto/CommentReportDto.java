package ru.MyCollection.App.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import ru.MyCollection.App.exception.ValidationErrorMessage;

import jakarta.validation.constraints.*;
import lombok.*;
import ru.MyCollection.App.model.*;
import ru.MyCollection.App.model.entityEnums.*;
import java.time.OffsetDateTime;
import java.util.Collection;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class CommentReportDto {
    Long id;
    @NotNull(message = ValidationErrorMessage.NOT_NULL)
    CommentEntity comment;
    @NotBlank(message = ValidationErrorMessage.NOT_BLANK)
    String message;
    ReportStatus status;
    @JsonIgnoreProperties({
            "email",
            "passwordHash",
            "roles",
            "emailVerifiedAt",
            "createdAt",
            "updateAt",
            "lastLoginAt",
            "isDeleted"
    })
    UserEntity checkerModerator;
    Boolean isDeleted;
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @JsonIgnoreProperties({"email", "passwordHash", "roles", "emailVerifiedAt", "createdAt", "updateAt", "lastLoginAt", "isDeleted"})
    UserEntity author;
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    OffsetDateTime createdAt;
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    OffsetDateTime checkedAt;
}

