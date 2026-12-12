package ru.MyCollection.App.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.MyCollection.App.model.CollectionAuctionBidEntity;
import java.util.*;
public interface CollectionAuctionBidRepository extends JpaRepository<CollectionAuctionBidEntity, Long> {
    Optional<CollectionAuctionBidEntity> findByIdAndIsDeletedFalse(Long id);
    List<CollectionAuctionBidEntity> findAllByIsDeletedFalse();
    boolean existsByIdAndIsDeletedFalse(Long id);
}
