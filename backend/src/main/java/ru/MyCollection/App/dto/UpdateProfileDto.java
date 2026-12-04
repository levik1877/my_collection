package ru.MyCollection.App.dto;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class UpdateProfileDto {
    @Size(max = 255)
    @Pattern(regexp = "(?s).*\\S.*")
    private String publicName;
    @Size(max = 4000)
    private String description;
    @Positive
    private Long avatarFileId;
    @Positive
    private Long coverFileId;
    @Positive
    private Long locationId;
}
