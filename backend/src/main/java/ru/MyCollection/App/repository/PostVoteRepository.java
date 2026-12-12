package ru.MyCollection.App.repository;
import org.springframework.data.jpa.repository.JpaRepository;
import ru.MyCollection.App.model.PostVoteEntity;
import java.util.Optional;
import java.util.List;
public interface PostVoteRepository extends JpaRepository<PostVoteEntity, PostVoteEntity.Key> {
    List<PostVoteEntity> findAllByIsDeletedFalse();
    Optional<PostVoteEntity> findByTargetIdAndUserId(Long targetId, Long userId);
    long countByTargetIdAndValueAndIsDeletedFalse(Long targetId, Integer value);
    Optional<PostVoteEntity> findByTargetIdAndUserIdAndIsDeletedFalse(Long targetId, Long userId);
    void deleteByTargetId(Long targetId);
}
