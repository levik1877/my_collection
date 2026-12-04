package ru.MyCollection.App.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class ProfileResponseDto {
    Long id;
    Long ownerId;
    String publicName;
    String description;
    Integer reputation;
    Long avatarFileId;
    Long coverFileId;
    String avatarFilename;
    String coverFilename;
    Long locationId;
    String country;
    String city;
}
