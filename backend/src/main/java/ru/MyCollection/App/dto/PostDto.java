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
public class PostDto {
    Long id;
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
    AuthorDto author;
    @NotNull(message = ValidationErrorMessage.NOT_NULL)
    CommunityDto community;
    @NotBlank(message = ValidationErrorMessage.NOT_BLANK)
    @Size(max = 255, message = ValidationErrorMessage.SIZE_MAX)
    String title;
    @NotBlank(message = ValidationErrorMessage.NOT_BLANK)
    String body;
    OffsetDateTime createdAt;
    Long upvoteCount;
    Long downvoteCount;
    PostStatus status;
    Collection<@NotNull(message = ValidationErrorMessage.NOT_NULL) TagEntity> tags;
    Boolean isDeleted;
    Collection<@NotNull(message = ValidationErrorMessage.NOT_NULL) UploadedFileEntity> media;
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    Integer myVote;
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    Long score;
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    Long commentCount;
}

