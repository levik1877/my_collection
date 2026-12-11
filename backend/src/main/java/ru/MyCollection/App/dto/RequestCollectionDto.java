package ru.MyCollection.App.dto;

import ru.MyCollection.App.exception.ValidationErrorMessage;
import jakarta.validation.constraints.*;
import lombok.*;
import java.time.OffsetDateTime;
import com.fasterxml.jackson.annotation.JsonProperty;
import ru.MyCollection.App.model.*;
import ru.MyCollection.App.model.entityEnums.RequestStatus;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class RequestCollectionDto {
    Long id;
    @NotNull(message = ValidationErrorMessage.NOT_NULL)
    SalesCollectionEntity salesCollection;
    RequestStatus status;
    UserEntity checkerModerator;
    Boolean isDeleted;
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    OffsetDateTime createAt;
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    OffsetDateTime checkedAt;
    @Size(max = 4000, message = ValidationErrorMessage.SIZE_MAX)
    String checkedMessage;
}

