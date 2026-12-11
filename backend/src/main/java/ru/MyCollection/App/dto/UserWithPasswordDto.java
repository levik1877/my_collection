package ru.MyCollection.App.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import ru.MyCollection.App.exception.ValidationErrorMessage;
import ru.MyCollection.App.model.RoleEntity;

import java.time.LocalDate;
import java.util.Collection;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class UserWithPasswordDto {
    @Positive(message = ValidationErrorMessage.POSITIVE)
    Long id;
    @NotNull(message = ValidationErrorMessage.NOT_NULL)
    Collection<@NotNull(message = ValidationErrorMessage.NOT_NULL) RoleEntity> roles;
    @NotBlank(message = ValidationErrorMessage.NOT_BLANK)
    @Size(min = 3,
            max = 50, message = ValidationErrorMessage.SIZE_RANGE)
    String username;
    @NotBlank(message = ValidationErrorMessage.NOT_BLANK)
    @Size(min = 8,
            max = 72, message = ValidationErrorMessage.SIZE_RANGE)
    String password;
    @NotBlank(message = ValidationErrorMessage.NOT_BLANK)
    @Email(message = ValidationErrorMessage.INVALID_EMAIL)
    @Size(max = 255, message = ValidationErrorMessage.SIZE_MAX)
    String email;
    LocalDate emailVerifiedAt;
    LocalDate createdAt;
    LocalDate updateAt;
    LocalDate lastLoginAt;
    Boolean isDeleted;
}
