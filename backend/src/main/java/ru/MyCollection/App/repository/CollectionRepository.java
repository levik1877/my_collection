package ru.MyCollection.App.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.MyCollection.App.model.CollectionEntity;

public interface CollectionRepository extends JpaRepository<CollectionEntity, Long> {
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("select e from CollectionEntity e where e.id = :id")
    java.util.Optional<CollectionEntity> findByIdForUpdate(
            @org.springframework.data.repository.query.Param("id") Long id
    );
}
