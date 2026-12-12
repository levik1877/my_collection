package ru.MyCollection.App.dto;

import lombok.*;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import ru.MyCollection.App.exception.ValidationErrorMessage;
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CreateAuctionBidDto {
    @NotNull(message = ValidationErrorMessage.NOT_NULL)
    @Positive(message = ValidationErrorMessage.POSITIVE)
    @Digits(integer = 17, fraction = 2, message = ValidationErrorMessage.DIGITS)
    BigDecimal amount;
}
