package ru.MyCollection.App.repository;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import ru.MyCollection.App.model.SalesCollectionEntity;

import java.util.List;

public interface SalesCollectionRepository extends JpaRepository<SalesCollectionEntity, Long> {
    @Query("""
            select s from SalesCollectionEntity s where s.isDeleted = false
            and s.collection.isDeleted = false and s.collection.owner.isDeleted = false
            and s.status = ru.MyCollection.App.model.entityEnums.SalesStatus.APPROVED
            order by s.createdAt desc, s.id desc
            """)
    List<SalesCollectionEntity> findApprovedAdvertisements();
    boolean existsByCollectionId(Long id);
}

