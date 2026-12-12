package ru.MyCollection.App.dto;

import lombok.*;
import jakarta.validation.constraints.NotNull;
import ru.MyCollection.App.exception.ValidationErrorMessage;
import ru.MyCollection.App.model.entityEnums.AuctionStatus;
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AuctionReviewDto {
    @NotNull(message = ValidationErrorMessage.NOT_NULL)
    AuctionStatus status;
}
