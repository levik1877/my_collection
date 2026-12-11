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
public class CommentDto {
    Long id;
    @NotNull(message = ValidationErrorMessage.NOT_NULL)
    EntityReferenceDto post;
    @JsonIgnoreProperties({
            "email",
            "passwordHash",
            "roles",
            "emailVerifiedAt",
            "createdAt",
            "updateAt",
            "lastLoginAt",
            "isDeleted"})
    AuthorDto author;
    EntityReferenceDto parent;
    @NotBlank(message = ValidationErrorMessage.NOT_BLANK)
    String body;
    OffsetDateTime createdAt;
    Long upvoteCount;
    Long downvoteCount;
    Boolean isDeleted;
    Collection<@NotNull(message = ValidationErrorMessage.NOT_NULL) UploadedFileEntity> media;
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    Integer myVote;
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    Long score;
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    Long replyCount;
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    Long parentId;
}

