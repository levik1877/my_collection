package ru.MyCollection.App.repository;
import org.springframework.data.jpa.repository.JpaRepository;
import ru.MyCollection.App.model.SalesCollectionEntity;

public interface SalesCollectionRepository extends JpaRepository<SalesCollectionEntity, Long> {
    @org.springframework.data.jpa.repository.Query("""
            select s from SalesCollectionEntity s where s.isDeleted = false
            and s.collection.isDeleted = false and s.collection.owner.isDeleted = false
            and s.status = ru.MyCollection.App.model.entityEnums.SalesStatus.APPROVED
            order by s.createdAt desc, s.id desc
            """)
    java.util.List<SalesCollectionEntity> findApprovedAdvertisements();
    boolean existsByCollectionId(Long id);
}

