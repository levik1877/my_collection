package ru.MyCollection.App.dto;
import lombok.*;
import jakarta.validation.constraints.*;
import ru.MyCollection.App.exception.ValidationErrorMessage;
@Data
@NoArgsConstructor
@AllArgsConstructor
public class TagSuggestionDto {
    @NotNull(message = ValidationErrorMessage.NOT_NULL)
    Type type;
    @NotBlank(message = ValidationErrorMessage.NOT_BLANK)
    @Size(max = 255, message = ValidationErrorMessage.SIZE_MAX)
    String title;
    @NotNull(message = ValidationErrorMessage.NOT_NULL)
    @Size(max = 12000, message = ValidationErrorMessage.SIZE_MAX)
    String description;
    public enum Type { POST, COMMUNITY, COLLECTION, ITEM }
}
