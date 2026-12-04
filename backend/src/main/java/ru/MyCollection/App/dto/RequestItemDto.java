package ru.MyCollection.App.dto;
import jakarta.validation.constraints.*;
import lombok.*;
import ru.MyCollection.App.model.*;
import ru.MyCollection.App.model.entityEnums.RequestStatus;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class RequestItemDto {
    Long id;
    @NotNull
    SalesItemEntity salesItem;
    RequestStatus status;
    UserEntity checkerModerator;
    Boolean isDeleted;
}

