package ru.MyCollection.App.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class CreateProfileDto {
    @NotBlank
    @Size(max = 255)
    private String publicName;
    @Positive
    private Long avatarFileId;
    @Positive
    private Long coverFileId;
    @Positive
    private Long locationId;
    private String description;
}
