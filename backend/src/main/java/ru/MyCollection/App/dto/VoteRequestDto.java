package ru.MyCollection.App.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import ru.MyCollection.App.exception.ValidationErrorMessage;
import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class VoteRequestDto {
    @NotNull(message = ValidationErrorMessage.NOT_NULL)
    @Min(value = -1, message = ValidationErrorMessage.MIN_VALUE)
    @Max(value = 1, message = ValidationErrorMessage.MAX_VALUE)
    Integer value;
}
