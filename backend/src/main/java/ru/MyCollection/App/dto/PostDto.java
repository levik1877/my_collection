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
public class PostDto {
    Long id;
    @com.fasterxml.jackson.annotation.JsonIgnoreProperties({"email", "passwordHash", "roles", "emailVerifiedAt", "createdAt", "updateAt", "lastLoginAt", "isDeleted"})
    UserEntity author;
    @NotNull
    CommunityEntity community;
    @NotBlank
    @Size(max = 255)
    String title;
    @NotBlank
    String body;
    OffsetDateTime createdAt;
    Long upvoteCount;
    Long downvoteCount;
    PostStatus status;
    Collection<@NotNull TagEntity> tags;
    Boolean isDeleted;
}

