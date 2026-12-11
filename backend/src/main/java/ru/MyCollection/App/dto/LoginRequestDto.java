package ru.MyCollection.App.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;
import ru.MyCollection.App.exception.ValidationErrorMessage;

@Data
public class LoginRequestDto {
    @NotBlank(message = ValidationErrorMessage.NOT_BLANK)
    @Size(max = 50, message = ValidationErrorMessage.SIZE_MAX)
    private String username;
    @NotBlank(message = ValidationErrorMessage.NOT_BLANK)
    private String password;
}
