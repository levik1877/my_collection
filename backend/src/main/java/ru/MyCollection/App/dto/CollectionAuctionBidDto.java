package ru.MyCollection.App.dto;

import lombok.*;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CollectionAuctionBidDto {
    Long id;
    Long userId;
    BigDecimal amount;
    OffsetDateTime createdAt;
    Boolean isDeleted;
}
