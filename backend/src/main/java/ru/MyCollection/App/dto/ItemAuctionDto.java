package ru.MyCollection.App.dto;

import lombok.*;
import jakarta.validation.constraints.*;
import com.fasterxml.jackson.annotation.JsonProperty;
import ru.MyCollection.App.exception.ValidationErrorMessage;
import ru.MyCollection.App.model.entityEnums.AuctionStatus;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ItemAuctionDto {
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    Long id;

    @NotNull(message = ValidationErrorMessage.NOT_NULL)
    Long itemId;

    @NotNull(message = ValidationErrorMessage.NOT_NULL)
    @Positive(message = ValidationErrorMessage.POSITIVE)
    @Digits(integer = 17, fraction = 2, message = ValidationErrorMessage.DIGITS)
    BigDecimal startingPrice;

    @NotNull(message = ValidationErrorMessage.NOT_NULL)
    @Positive(message = ValidationErrorMessage.POSITIVE)
    @Digits(integer = 17, fraction = 2, message = ValidationErrorMessage.DIGITS)
    BigDecimal bidStep;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    AuctionStatus status;

    @NotNull(message = ValidationErrorMessage.NOT_NULL)
    OffsetDateTime startsAt;

    @NotNull(message = ValidationErrorMessage.NOT_NULL)
    OffsetDateTime endsAt;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    OffsetDateTime createdAt;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    OffsetDateTime updatedAt;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    Boolean isDeleted;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    List<ItemAuctionBidDto> bids;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    BigDecimal currentPrice;
}
