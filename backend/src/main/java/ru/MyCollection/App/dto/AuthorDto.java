package ru.MyCollection.App.dto;
import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AuthorDto {
    Long id;
    String username;
    String publicName;
    String avatarUrl;
}
