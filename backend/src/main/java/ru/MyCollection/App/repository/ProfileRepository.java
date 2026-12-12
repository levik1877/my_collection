package ru.MyCollection.App.repository;
import java.util.List;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import ru.MyCollection.App.model.ProfileEntity;

import java.util.Optional;

public interface ProfileRepository  extends JpaRepository<ProfileEntity, Long> {
    @Modifying(flushAutomatically = true)
    @Query("update ProfileEntity p set p.subscriberCount = p.subscriberCount + :delta where p.id = :id")
    int changeSubscriberCount(@Param("id") Long id, @Param("delta") long delta);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select p from ProfileEntity p where p.owner.id = :ownerId and p.isDeleted = false
            and p.id = (select max(p2.id) from ProfileEntity p2
                        where p2.owner.id = :ownerId and p2.isDeleted = false)
            """)
    Optional<ProfileEntity> findFirstByOwnerIdAndIsDeletedFalseOrderByIdDescForReputation(@Param("ownerId") Long ownerId);
    Optional<ProfileEntity> findByIdAndIsDeletedFalse(Long id);
    List<ProfileEntity> findAllByIsDeletedFalse();
    boolean existsByIdAndIsDeletedFalse(Long id);

    @Query("""
            select p from ProfileEntity p where p.isDeleted = false and p.owner.isDeleted = false
            and (locate(lower(:search), lower(p.publicName)) > 0 or locate(lower(:search), lower(p.owner.username)) > 0)
            and p.id = (select max(p2.id) from ProfileEntity p2 where p2.owner.id = p.owner.id and p2.isDeleted = false)
            order by p.id desc
            """)
    Slice<ProfileEntity> searchPublic(String search, Pageable pageable);
    boolean existsByAvatarFileIdAndIsDeletedFalse(Long id);
    boolean existsByCoverFileIdAndIsDeletedFalse(Long id);
    Optional<ProfileEntity> findFirstByOwnerIdAndIsDeletedFalseOrderByIdDesc(Long ownerId);
}
