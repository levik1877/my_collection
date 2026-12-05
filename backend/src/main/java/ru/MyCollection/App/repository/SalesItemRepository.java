package ru.MyCollection.App.repository;
import org.springframework.data.jpa.repository.JpaRepository;
import ru.MyCollection.App.model.SalesItemEntity;

public interface SalesItemRepository extends JpaRepository<SalesItemEntity, Long> {
    @org.springframework.data.jpa.repository.Query("""
            select s from SalesItemEntity s where s.isDeleted = false
            and s.item.isDeleted = false and s.item.user.isDeleted = false
            and s.item.collectionId.isDeleted = false
            and s.item.collectionId.owner.isDeleted = false
            and s.status = ru.MyCollection.App.model.entityEnums.SalesStatus.APPROVED
            order by s.createdAt desc, s.id desc
            """)
    java.util.List<SalesItemEntity> findApprovedAdvertisements();
    boolean existsByItemId(Long id);
}

