package ru.MyCollection.App.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class LikeCountDto {
    Long id;
    Long likeCount;
}
