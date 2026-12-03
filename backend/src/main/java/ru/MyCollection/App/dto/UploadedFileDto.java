package ru.MyCollection.App.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import ru.MyCollection.App.model.FileTypeEntity;
import java.time.OffsetDateTime;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class UploadedFileDto {
    Long id;
    Long uploaderId;
    String uri;
    @NotBlank
    @Size(max = 255)
    String name;
    FileTypeEntity type;
    Long sizeByte;
    OffsetDateTime createdAt;
    Boolean isDeleted;
}

