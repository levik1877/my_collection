package ru.MyCollection.App.repository;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import ru.MyCollection.App.model.SalesItemEntity;

import java.util.List;

public interface SalesItemRepository extends JpaRepository<SalesItemEntity, Long> {
    Optional<SalesItemEntity> findByIdAndIsDeletedFalse(Long id);
    List<SalesItemEntity> findAllByIsDeletedFalse();
    boolean existsByIdAndIsDeletedFalse(Long id);

    @Query("""
            select s from SalesItemEntity s where s.isDeleted = false
            and s.item.isDeleted = false and s.item.user.isDeleted = false
            and s.item.collectionId.isDeleted = false
            and s.item.collectionId.owner.isDeleted = false
            and s.status = ru.MyCollection.App.model.entityEnums.SalesStatus.APPROVED
            order by s.createdAt desc, s.id desc
            """)
    List<SalesItemEntity> findApprovedAdvertisements();
    boolean existsByItemId(Long id);
}

