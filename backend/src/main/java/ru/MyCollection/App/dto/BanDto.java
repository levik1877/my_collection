package ru.MyCollection.App.dto;
import lombok.*;
import ru.MyCollection.App.model.entityEnums.BanStatus;
import jakarta.validation.constraints.*;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import ru.MyCollection.App.model.UserEntity;
import ru.MyCollection.App.exception.ValidationErrorMessage;
import java.time.OffsetDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class BanDto {
    Long id;
    @NotNull(message = ValidationErrorMessage.NOT_NULL)
    @JsonIgnoreProperties({"passwordHash", "email", "roles", "emailVerifiedAt", "lastLoginAt"})
    UserEntity user;
    @NotBlank(message = ValidationErrorMessage.NOT_BLANK)
    @Size(max = 4000, message = ValidationErrorMessage.SIZE_MAX)
    String message;
    OffsetDateTime time;
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @JsonIgnoreProperties({"passwordHash", "email", "roles", "emailVerifiedAt", "lastLoginAt"})
    UserEntity moderator;
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    OffsetDateTime bannedAt;
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    Boolean isDeleted;
    BanStatus status;
    Long postReportId;
    Long commentReportId;
}
