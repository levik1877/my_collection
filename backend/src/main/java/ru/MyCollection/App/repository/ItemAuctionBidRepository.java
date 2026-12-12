package ru.MyCollection.App.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.MyCollection.App.model.ItemAuctionBidEntity;
import java.util.*;
public interface ItemAuctionBidRepository extends JpaRepository<ItemAuctionBidEntity, Long> {
    Optional<ItemAuctionBidEntity> findByIdAndIsDeletedFalse(Long id);
    List<ItemAuctionBidEntity> findAllByIsDeletedFalse();
    boolean existsByIdAndIsDeletedFalse(Long id);
}
