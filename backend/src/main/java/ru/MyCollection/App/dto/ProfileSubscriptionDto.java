package ru.MyCollection.App.dto;
import lombok.*;
import jakarta.validation.constraints.NotNull;
import com.fasterxml.jackson.annotation.JsonProperty;
import ru.MyCollection.App.exception.ValidationErrorMessage;
import java.time.OffsetDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ProfileSubscriptionDto {
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    Long id;
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    Long userId;
    @NotNull(message = ValidationErrorMessage.NOT_NULL)
    Long profileId;
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    OffsetDateTime subscribeAt;
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    Boolean isDeleted;
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    SubscriptionProfileDto profile;
}
