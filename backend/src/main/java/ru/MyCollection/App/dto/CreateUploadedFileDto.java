package ru.MyCollection.App.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.web.multipart.MultipartFile;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class CreateUploadedFileDto {
    @NotNull
    MultipartFile file;
    @NotNull
    @Positive
    Long uploaderId;
}

