package ru.MyCollection.App.dto;
import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class VoteRequestDto {
    @jakarta.validation.constraints.NotNull
    @jakarta.validation.constraints.Min(-1)
    @jakarta.validation.constraints.Max(1)
    Integer value;
}
