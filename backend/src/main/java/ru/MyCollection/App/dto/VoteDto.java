package ru.MyCollection.App.dto;
import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class VoteDto {
    Long upvoteCount;
    Long downvoteCount;
    Long score;
    Integer myVote;
}
