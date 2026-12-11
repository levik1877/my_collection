package ru.MyCollection.App.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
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
}

