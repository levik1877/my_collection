package ru.MyCollection.App.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;
import ru.MyCollection.App.exception.ValidationErrorMessage;

@Data
public class RegistrationUserDto {
    @NotBlank(message = ValidationErrorMessage.NOT_BLANK)
    @Size(min = 3, max = 50, message = ValidationErrorMessage.SIZE_RANGE)
    private String username;
    @NotBlank(message = ValidationErrorMessage.NOT_BLANK)
    @Size(min = 8, max = 72, message = ValidationErrorMessage.SIZE_RANGE)
    private String password;
    @NotBlank(message = ValidationErrorMessage.NOT_BLANK)
    @Size(min = 8, max = 72, message = ValidationErrorMessage.SIZE_RANGE)
    private String confirmPassword;
    @Email(message = ValidationErrorMessage.INVALID_EMAIL)
    @NotBlank(message = ValidationErrorMessage.NOT_BLANK)
    @Size(max = 255, message = ValidationErrorMessage.SIZE_MAX)
    private String email;
}
