package ru.MyCollection.App.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class SalesDto {
    Long id;
    String type;
    Long objectId;
    Long ownerId;
    String name;
    String description;
    BigDecimal price;
    OffsetDateTime createdAt;
    OffsetDateTime updatedAt;
    List<CatalogResponseDto.ImageDto> images;
    List<TagDto> tags;
    String location;
}
