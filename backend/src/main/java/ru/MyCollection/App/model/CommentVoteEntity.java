package ru.MyCollection.App.model;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.ColumnDefault;
import java.io.Serializable;

@Entity
@Table(name = "comment_vote")
@IdClass(CommentVoteEntity.Key.class)
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CommentVoteEntity {
    @Id
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "comment_id", nullable = false)
    private CommentEntity target;

    @Id
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private UserEntity user;

    @Column(name = "vote_value", nullable = false)
    private Integer value;

    @Column(name = "is_deleted", nullable = false)
    @ColumnDefault("false")
    private Boolean isDeleted = false;

    public CommentVoteEntity(CommentEntity target, UserEntity user, Integer value) {
        this(target, user, value, false);
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Key implements Serializable {
        private Long target;
        private Long user;
    }
}
