package ru.MyCollection.App.dto;

import ru.MyCollection.App.exception.ValidationErrorMessage;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class RoleDto {
    Long id;
    @NotBlank(message = ValidationErrorMessage.NOT_BLANK)
    @Size(max = 50, message = ValidationErrorMessage.SIZE_MAX)
    String name;
    Boolean isDeleted;
}
