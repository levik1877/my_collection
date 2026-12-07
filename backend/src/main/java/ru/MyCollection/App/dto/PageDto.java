package ru.MyCollection.App.dto;
import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PageDto<T> {
    java.util.List<T> content;
    int page;
    int size;
    boolean hasNext;
}
