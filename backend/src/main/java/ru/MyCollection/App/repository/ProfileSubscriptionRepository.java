package ru.MyCollection.App.repository;
import org.springframework.data.jpa.repository.JpaRepository;
import ru.MyCollection.App.model.ProfileSubscriptionEntity;
import java.util.List;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;
public interface ProfileSubscriptionRepository extends JpaRepository<ProfileSubscriptionEntity, Long> {
    Optional<ProfileSubscriptionEntity> findByIdAndIsDeletedFalse(Long id);
    List<ProfileSubscriptionEntity> findAllByIsDeletedFalse();
    boolean existsByIdAndIsDeletedFalse(Long id);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<ProfileSubscriptionEntity> findByUserIdAndProfileId(Long userId, Long profileId);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from ProfileSubscriptionEntity s where s.id = :id")
    Optional<ProfileSubscriptionEntity> findByIdForUpdate(@Param("id") Long id);
    List<ProfileSubscriptionEntity> findAllByUserIdAndIsDeletedFalse(Long userId);
}
