package ru.MyCollection.App.repository;

import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import ru.MyCollection.App.model.CollectionAuctionEntity;
import java.util.*;
public interface CollectionAuctionRepository extends JpaRepository<CollectionAuctionEntity, Long> {
    Optional<CollectionAuctionEntity> findByIdAndIsDeletedFalse(Long id);
    List<CollectionAuctionEntity> findAllByIsDeletedFalse();
    boolean existsByIdAndIsDeletedFalse(Long id);
    List<CollectionAuctionEntity> findAllByCollectionIdAndIsDeletedFalse(Long id);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from CollectionAuctionEntity a where a.id = :id and a.isDeleted = false")
    Optional<CollectionAuctionEntity> findByIdForUpdate(@Param("id") Long id);
}
