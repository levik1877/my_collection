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
public class PostReportDto {
    Long id;
    @NotNull
    PostEntity post;
    @NotBlank
    String message;
    ReportStatus status;
    @com.fasterxml.jackson.annotation.JsonIgnoreProperties({"email", "passwordHash", "roles", "emailVerifiedAt", "createdAt", "updateAt", "lastLoginAt", "isDeleted"})
    UserEntity checkerModerator;
    Boolean isDeleted;
}

