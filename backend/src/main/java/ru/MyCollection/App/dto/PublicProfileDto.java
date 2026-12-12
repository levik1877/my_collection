package ru.MyCollection.App.dto;
import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PublicProfileDto {
    Long userId;
    String username;
    String publicName;
    String description;
    String avatarUrl;
    String coverUrl;
    Long communityId;
    Integer reputation;
    String country;
    String city;
    Long subscriberCount;
    Long profileId;
}
