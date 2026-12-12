package ru.MyCollection.App.repository;
import org.springframework.data.jpa.repository.JpaRepository;
import ru.MyCollection.App.model.CommentVoteEntity;
import java.util.Optional;
import java.util.List;
public interface CommentVoteRepository extends JpaRepository<CommentVoteEntity, CommentVoteEntity.Key> {
    List<CommentVoteEntity> findAllByIsDeletedFalse();
    Optional<CommentVoteEntity> findByTargetIdAndUserId(Long targetId, Long userId);
    long countByTargetIdAndValueAndIsDeletedFalse(Long targetId, Integer value);
    Optional<CommentVoteEntity> findByTargetIdAndUserIdAndIsDeletedFalse(Long targetId, Long userId);
    void deleteByTargetId(Long targetId);
}
