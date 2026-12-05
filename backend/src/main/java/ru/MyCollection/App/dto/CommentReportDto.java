package ru.MyCollection.App.dto;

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
    @NotNull
    CommentEntity comment;
    @NotBlank
    String message;
    ReportStatus status;
    @com.fasterxml.jackson.annotation.JsonIgnoreProperties({"email", "passwordHash", "roles", "emailVerifiedAt", "createdAt", "updateAt", "lastLoginAt", "isDeleted"})
    UserEntity checkerModerator;
    Boolean isDeleted;
}

