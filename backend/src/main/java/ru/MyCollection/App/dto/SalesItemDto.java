package ru.MyCollection.App.dto;

import jakarta.validation.constraints.*;
import lombok.*;
import ru.MyCollection.App.model.*;
import ru.MyCollection.App.model.entityEnums.SalesStatus;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class SalesItemDto {
    Long id;
    @NotNull
    ItemEntity item;
    @NotNull
    @DecimalMin("0.00")
    @Digits(
            integer = 17,
            fraction = 2
    )
    BigDecimal price;
    OffsetDateTime createdAt;
    OffsetDateTime updatedAt;
    SalesStatus status;
    Boolean isDeleted;
}

