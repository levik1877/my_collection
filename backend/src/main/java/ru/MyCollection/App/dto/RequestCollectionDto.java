package ru.MyCollection.App.dto;
import jakarta.validation.constraints.*;
import lombok.*;
import ru.MyCollection.App.model.*;
import ru.MyCollection.App.model.entityEnums.RequestStatus;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class RequestCollectionDto {
    Long id;
    @NotNull
    SalesCollectionEntity salesCollection;
    RequestStatus status;
    UserEntity checkerModerator;
    Boolean isDeleted;
}

