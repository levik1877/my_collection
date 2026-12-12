package ru.MyCollection.App.repository;

import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import ru.MyCollection.App.model.ItemAuctionEntity;
import java.util.*;
public interface ItemAuctionRepository extends JpaRepository<ItemAuctionEntity, Long> {
    Optional<ItemAuctionEntity> findByIdAndIsDeletedFalse(Long id);
    List<ItemAuctionEntity> findAllByIsDeletedFalse();
    boolean existsByIdAndIsDeletedFalse(Long id);
    List<ItemAuctionEntity> findAllByItemIdAndIsDeletedFalse(Long id);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from ItemAuctionEntity a where a.id = :id and a.isDeleted = false")
    Optional<ItemAuctionEntity> findByIdForUpdate(@Param("id") Long id);
}
