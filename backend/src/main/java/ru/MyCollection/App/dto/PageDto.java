package ru.MyCollection.App.dto;

import java.util.List;
import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PageDto<T> {
    List<T> content;
    int page;
    int size;
    boolean hasNext;
}
