package ru.MyCollection.App.dto;

import ru.MyCollection.App.exception.ValidationErrorMessage;
import jakarta.validation.constraints.*;
import lombok.*;
import ru.MyCollection.App.model.*;
import ru.MyCollection.App.model.entityEnums.RequestStatus;
import ru.MyCollection.App.model.entityEnums.SalesStatus;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class SalesCollectionDto {
    Long id;
    @NotNull(message = ValidationErrorMessage.NOT_NULL)
    CollectionEntity collection;
    @NotNull(message = ValidationErrorMessage.NOT_NULL)
    @DecimalMin(value = "0.00", message = ValidationErrorMessage.DECIMAL_MIN)
    @Digits(integer = 17,
            fraction = 2, message = ValidationErrorMessage.DIGITS)
    BigDecimal price;
    OffsetDateTime createdAt;
    OffsetDateTime updatedAt;
    SalesStatus status;
    Boolean isDeleted;
    @Size(max = 1000, message = ValidationErrorMessage.SIZE_MAX)
    String location;
}

