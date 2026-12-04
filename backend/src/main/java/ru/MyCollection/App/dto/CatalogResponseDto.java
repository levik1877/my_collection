package ru.MyCollection.App.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class CatalogResponseDto {
    Long id;
    Long ownerId;
    Long collectionId;
    String name;
    String description;
    String visibility;
    String status;
    Long coverFileId;
    String coverFilename;
    List<TagDto> tags;
    List<ImageDto> images;
    Long likeCount;

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    public static class ImageDto {
        Long id;
        String filename;
    }
}

