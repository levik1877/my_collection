package ru.MyCollection.App.repository;
import org.springframework.data.jpa.repository.JpaRepository;
import ru.MyCollection.App.model.CommentVoteEntity;
import java.util.Optional;
public interface CommentVoteRepository extends JpaRepository<CommentVoteEntity, CommentVoteEntity.Key> {
    Optional<CommentVoteEntity> findByTargetIdAndUserId(Long targetId, Long userId);
    long countByTargetIdAndValue(Long targetId, Integer value);
    void deleteByTargetId(Long targetId);
}
