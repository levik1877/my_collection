package ru.MyCollection.App.dto;

import ru.MyCollection.App.exception.ValidationErrorMessage;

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
    @NotNull(message = ValidationErrorMessage.NOT_NULL)
    MultipartFile file;
    @NotNull(message = ValidationErrorMessage.NOT_NULL)
    @Positive(message = ValidationErrorMessage.POSITIVE)
    Long uploaderId;
}

