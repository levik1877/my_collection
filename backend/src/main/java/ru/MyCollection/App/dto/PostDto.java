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
    AuthorDto author;
    @NotNull
    CommunityDto community;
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
    Collection<@NotNull UploadedFileEntity> media;
    @com.fasterxml.jackson.annotation.JsonProperty(access = com.fasterxml.jackson.annotation.JsonProperty.Access.READ_ONLY)
    Integer myVote;
    @com.fasterxml.jackson.annotation.JsonProperty(access = com.fasterxml.jackson.annotation.JsonProperty.Access.READ_ONLY)
    Long score;
    @com.fasterxml.jackson.annotation.JsonProperty(access = com.fasterxml.jackson.annotation.JsonProperty.Access.READ_ONLY)
    Long commentCount;
}

