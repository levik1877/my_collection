package ru.MyCollection.App.repository;
import org.springframework.data.jpa.repository.JpaRepository;
import ru.MyCollection.App.model.PostVoteEntity;
import java.util.Optional;
public interface PostVoteRepository extends JpaRepository<PostVoteEntity, PostVoteEntity.Key> {
    Optional<PostVoteEntity> findByTargetIdAndUserId(Long targetId, Long userId);
    long countByTargetIdAndValue(Long targetId, Integer value);
    void deleteByTargetId(Long targetId);
}
