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
public class CommentDto {
    Long id;
    @NotNull
    PostEntity post;
    @com.fasterxml.jackson.annotation.JsonIgnoreProperties({"email", "passwordHash", "roles", "emailVerifiedAt", "createdAt", "updateAt", "lastLoginAt", "isDeleted"})
    UserEntity author;
    CommentEntity parent;
    @NotBlank
    String body;
    OffsetDateTime createdAt;
    Long upvoteCount;
    Long downvoteCount;
    Boolean isDeleted;
}

